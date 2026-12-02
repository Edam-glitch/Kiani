"""Validate paths and object modes before saving an untrusted AI patch."""
import subprocess
import re

def git(*args):
    return subprocess.check_output(["git", *args])

paths = git("diff", "--cached", "--name-only", "-z", "--no-renames").split(b"\0")
paths = [p.decode("utf-8", "strict") for p in paths if p]
assert paths, "Empty patch"
exact = {"app/build.gradle.kts", "gradle/libs.versions.toml", "build.gradle.kts",
         "settings.gradle.kts", "gradle.properties", "firestore.rules",
         "firestore.test.js", "DEVELOPMENT_LOG.md"}
prefixes = ("app/src/", "games/", "docs/")
for p in paths:
    assert p in exact or p.startswith(prefixes), f"Protected path: {p}"
    assert not re.search(r"(^|/)(\.git[^/]*|\.env[^/]*|opencode\.jsonc?|.*keystore.*|.*\.jks|.*\.pem|.*\.p12|.*\.key|google-services\.json|firebase_applet_config\.xml|.*credentials.*|.*secrets.*)(/|$)", p, re.I), f"Sensitive path: {p}"
    entries = git("ls-files", "--stage", "-z", "--", p).split(b"\0")
    for entry in entries:
        if entry:
            assert entry.split(b" ",1)[0] in (b"100644",b"100755"), f"Unsafe mode: {p}"
print(f"Validated {len(paths)} changed paths; no execution of proposed code.")
