import contextlib
import importlib.util
import io
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("google_qa", Path(__file__).with_name("check-google-qa.py"))
qa = importlib.util.module_from_spec(spec)
spec.loader.exec_module(qa)


class GoogleQaPreflightTest(unittest.TestCase):
    def preflight(self, serial="qa-phone", qemu="0", sdk="24", play=True, approved=True, status="device"):
        cert = "a" * 40
        web = "fixture.apps.googleusercontent.com"
        project = "demo-physical-qa"
        config = {
            "project_info": {"project_id": project},
            "client": [{
                "client_info": {"android_client_info": {"package_name": qa.PACKAGE}},
                "oauth_client": [
                    {"client_type": 1, "android_info": {"package_name": qa.PACKAGE, "certificate_hash": cert}},
                    {"client_type": 3, "client_id": web},
                ],
            }],
        }

        def execute(command, **kwargs):
            if "-s" in command:
                self.assertEqual(command[2], serial)
            last = command[-1]
            props = {"ro.kernel.qemu": qemu, "ro.boot.qemu": "", "ro.build.version.sdk": sdk}
            if last in props:
                output = props[last]
            elif last == "com.google.android.gms":
                output = "package:/system/GmsCore.apk" if play else ""
            elif "packagename" in command:
                output = qa.PACKAGE
            elif "resources" in command:
                output = "\n".join(f'  resource 0x7f000001 string/{name}\n    () "{value}"' for name, value in
                                   [("project_id", project), ("default_web_client_id", web), ("firestore_database_id", "qa-db")])
            elif "devices" in command:
                output = f"List of devices attached\n{serial}\t{status}\n"
            else:
                output = f"Signer #1 certificate SHA-1 digest: {cert}"
            return subprocess.CompletedProcess(command, 0, stdout=output)

        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "qa.json"
            path.write_text(json.dumps(config))
            args = ["preflight", "--apk", "fixture.apk", "--sdk", folder, "--config", str(path)]
            if approved:
                args.extend(["--project-id", project, "--database-id", "qa-db"])
            report = io.StringIO()
            with patch.object(qa.sys, "argv", args), patch.object(qa.subprocess, "run", side_effect=execute), contextlib.redirect_stdout(report):
                result = qa.main()
        for private in (web, project, serial, cert):
            self.assertNotIn(private, report.getvalue())
        return result

    def test_accepts_approved_config_and_compatible_phone(self):
        self.assertEqual(self.preflight(), 0)

    def test_rejects_emulator_even_with_play_services(self):
        self.assertEqual(self.preflight(qemu="1"), 1)
        self.assertEqual(self.preflight(serial="emulator-5554"), 1)

    def test_rejects_unsupported_or_unauthorized_devices(self):
        self.assertEqual(self.preflight(sdk="23"), 1)
        self.assertEqual(self.preflight(play=False), 1)
        self.assertEqual(self.preflight(status="unauthorized"), 1)

    def test_requires_explicit_qa_project_and_database(self):
        self.assertEqual(self.preflight(approved=False), 1)


if __name__ == "__main__":
    unittest.main()
