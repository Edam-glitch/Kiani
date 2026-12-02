"""Regression tests for catalog staging; no network, Android or wallet writes."""
import importlib.util
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("stage_catalog", Path(__file__).with_name("stage-catalog-models.py"))
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)


class CatalogStageTest(unittest.TestCase):
    def test_real_plan(self):
        selected, notices = mod.plan(
            mod.read_json(mod.ROOT / "docs/catalog/mochi-v2.json"),
            mod.read_json(mod.ROOT / "docs/catalog/mochi-asset-worklist.json"),
            mod.read_json(mod.ROOT / "tools/dev/mochi-packs.lock.json"))
        self.assertEqual(len(selected), 15)
        self.assertEqual(len({i for i, _ in selected}), 15)
        self.assertEqual(set(notices), {"LICENSE", "README.md"})

    def test_stage_rejects_tampered_source_and_preserves_output(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            cache = root / "cache"
            model = cache / "kenney-models/packs/test.glb"
            model.parent.mkdir(parents=True)
            # Minimal GLB header for integrity-check regression, not a renderable catalog asset.
            blob = b"glTF" + (2).to_bytes(4, "little") + (12).to_bytes(4, "little")
            model.write_bytes(blob)
            source = {"pack": "kenney-models", "path": "packs/test.glb",
                      "size": len(blob), "sha": mod.git_blob(blob)}
            notices = {}
            for name in ("LICENSE", "README.md"):
                data = name.encode()
                (cache / "kenney-models" / name).write_bytes(data)
                notices[name] = {"size": len(data), "sha": mod.git_blob(data)}
            selected = [("v2_test", source)]
            output = root / "out"
            mod.stage(cache, output, selected, notices)
            self.assertEqual((output / "v2_test.glb").read_bytes(), blob)
            with self.assertRaises(ValueError):
                mod.stage(cache, output, selected, notices)
            model.write_bytes(blob + b"x")
            with self.assertRaises(ValueError):
                mod.stage(cache, root / "bad", selected, notices)
            self.assertFalse((root / "bad").exists())
            self.assertEqual((output / "v2_test.glb").read_bytes(), blob)


if __name__ == "__main__":
    unittest.main()
