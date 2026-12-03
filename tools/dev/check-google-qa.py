"""Read-only Google sign-in QA preflight. Does not upload or print OAuth IDs."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys

PACKAGE = "com.aistudio.menti.kxrzpm"


def apk_default_string(resources, name):
    marker = re.compile(r"^\s+resource 0x[0-9a-f]+ string/" + re.escape(name) + r"$", re.I)
    lines = (resources or "").splitlines()
    for index, line in enumerate(lines[:-1]):
        if marker.fullmatch(line):
            value = re.fullmatch(r'\s+\(\) "([^"]*)"', lines[index + 1])
            return value[1] if value else None
    return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, default=Path("app/google-services.json"))
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--sdk", type=Path, default=os.environ.get("ANDROID_HOME"))
    parser.add_argument("--project-id", help="Identificador del proyecto Firebase aprobado para QA")
    parser.add_argument("--database-id", help="Identificador de la base autorizada de QA")
    parser.add_argument("--serial", help="Dispositivo ADB elegido si hay varios conectados")
    args = parser.parse_args()
    failed = []

    def check(label, condition):
        print(("OK " if condition else "BLOCKED ") + label)
        if not condition:
            failed.append(label)

    web_ids = set()
    project_id = None
    try:
        data = json.loads(args.config.read_text())
        clients = [c for c in data.get("client", [])
                   if c.get("client_info", {}).get("android_client_info", {})
                   .get("package_name") == PACKAGE]
        web_clients = [o for c in clients for o in c.get("oauth_client", [])
                       if o.get("client_type") == 3 and
                       o.get("client_id", "").endswith(".apps.googleusercontent.com")]
        check("Config contains expected package", bool(clients))
        check("Web OAuth client declared", bool(web_clients))
        web_ids = {client["client_id"] for client in web_clients}
        project_id = data.get("project_info", {}).get("project_id")
    except (OSError, ValueError, TypeError, AttributeError):
        clients = []
        check("Readable private QA Firebase configuration", False)

    if args.sdk is None:
        check("Android SDK configured", False)
        return 1

    tools = args.sdk / "build-tools" / "36.0.0"
    def run(*command):
        try:
            return subprocess.run([str(c) for c in command], capture_output=True,
                                  text=True, timeout=60, check=True).stdout
        except (OSError, subprocess.SubprocessError):
            return None

    certs = run(tools / "apksigner", "verify", "--print-certs", args.apk)
    check("APK signature verifies", certs is not None)
    package = run(tools / "aapt2", "dump", "packagename", args.apk)
    check("APK has expected application ID", package is not None and package.strip() == PACKAGE)
    cert_sha1 = set(re.findall(r"certificate SHA-1 digest:\s*([0-9a-fA-F]{40})",
                              certs or "", flags=re.I))
    registered = {o.get("android_info", {}).get("certificate_hash", "").replace(":", "").lower()
                  for c in clients for o in c.get("oauth_client", [])
                  if o.get("client_type") == 1 and
                  o.get("android_info", {}).get("package_name") == PACKAGE}
    check("APK certificate matches Android OAuth registration in config",
          bool({s.lower() for s in cert_sha1} & registered))
    resources = run(tools / "aapt2", "dump", "resources", args.apk)
    check("APK embeds the authorized Web OAuth client",
          apk_default_string(resources, "default_web_client_id") in web_ids)
    check("APK Firebase project matches QA config",
          bool(project_id and apk_default_string(resources, "project_id") == project_id))
    check("Firebase config matches the explicitly approved QA project",
          bool(args.project_id and project_id == args.project_id))
    database = apk_default_string(resources, "firestore_database_id")
    check("APK contains a Firestore database name", bool(database))
    check("APK Firestore database matches the explicitly approved QA database",
          bool(args.database_id and database == args.database_id))
    adb = args.sdk / "platform-tools" / "adb"
    devices = run(adb, "devices", "-l")
    attached = [fields[0] for line in (devices or "").splitlines()
                if len(fields := line.split()) >= 2 and fields[1] == "device"]
    selected = args.serial if args.serial in attached else None
    if args.serial is None and len(attached) == 1:
        selected = attached[0]
    check("One authorized ADB device selected (use --serial if more than one)", selected is not None)
    if selected is not None:
        def device(*command):
            return run(adb, "-s", selected, "shell", *command)

        qemu = [device("getprop", name) for name in ("ro.kernel.qemu", "ro.boot.qemu")]
        check("Selected device does not report emulator indicators",
              not selected.startswith("emulator-") and all(value is not None and value.strip() != "1" for value in qemu))
        api = (device("getprop", "ro.build.version.sdk") or "").strip()
        check("Selected device has Android API 24 or later", api.isascii() and api.isdecimal() and int(api) >= 24)
        check("Google Play Services installed on the selected device",
              (device("pm", "path", "com.google.android.gms") or "").strip().startswith("package:"))
    print("Preflight only: Google provider, account picker and authentication still require live QA.")
    return int(bool(failed))


if __name__ == "__main__":
    sys.exit(main())
