"""Read-only Google sign-in QA preflight. Does not upload or print OAuth IDs."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys

PACKAGE = "com.aistudio.menti.kxrzpm"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", type=Path, default=Path("app/google-services.json"))
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--sdk", type=Path, default=os.environ.get("ANDROID_HOME"))
    args = parser.parse_args()
    failed = []

    def check(label, condition):
        print(("OK " if condition else "BLOCKED ") + label)
        if not condition:
            failed.append(label)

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
    devices = run(args.sdk / "platform-tools" / "adb", "devices", "-l")
    attached = [line for line in (devices or "").splitlines()[1:]
                if len(line.split()) >= 2 and line.split()[1] == "device"]
    check("Authorized Android device available", bool(attached))
    print("Preflight only: Google provider, account picker and authentication still require live QA.")
    return int(bool(failed))


if __name__ == "__main__":
    sys.exit(main())
