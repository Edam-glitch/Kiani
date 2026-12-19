"""Exercise the actual transcoder only in a temporary game workspace."""
import pathlib
import shutil
import subprocess
import sys
import tempfile
import unittest
import wave

@unittest.skipUnless(shutil.which('ffmpeg'), 'ffmpeg unavailable')
class TycoonAudioTest(unittest.TestCase):
    def test_replaced_sound_drops_only_the_obsolete_uid(self):
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory) / "tycoon"
            sounds = root / "sounds"
            sounds.mkdir(parents=True)
            source = sounds / 'click.ogg'
            subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-f', 'lavfi',
                            '-i', 'sine=frequency=440:duration=0.1', '-c:a', 'libvorbis', str(source)], check=True)
            other = '[ext_resource type="Texture2D" uid="uid://keep" path="res://icon.png" id="2"]'
            original = '[ext_resource type="AudioStream" uid="uid://old" path="res://sounds/click.ogg" id="1"]'
            expected = '[ext_resource type="AudioStream" path="res://sounds/click.wav" id="1"]'
            for name in ('scene.tscn','sample.tres'):
                (root/name).write_text(original+'\n'+other+'\n')
            tool = pathlib.Path(__file__).resolve().parents[1] / "arcade" / "prepare-audio.py"
            for _ in range(2):
                subprocess.run([sys.executable, str(tool), directory], check=True)
                for name in ('scene.tscn','sample.tres'):
                    self.assertEqual((root/name).read_text(),expected+'\n'+other+'\n')
            with wave.open(str(sounds/'click.wav'),'rb') as track:
                self.assertEqual((track.getnchannels(),track.getframerate()),(1,22050))
                self.assertGreater(track.getnframes(),0)

    def test_only_exact_sound_references_change(self):
        with tempfile.TemporaryDirectory() as directory:
            for game in ("platformer", "city-builder", "farm", "tycoon"):
                root = pathlib.Path(directory) / game
                (root / "sounds").mkdir(parents=True)
                subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-f', 'lavfi',
                                '-i', 'sine=duration=0.1', '-c:a', 'libvorbis',
                                str(root / 'sounds/click.ogg')], check=True)
                unrelated = ['res://other/doubleclick.ogg', 'res://other/click.ogg',
                             'res://sounds/click.ogg.import', 'doubleclick.ogg']
                paths = ['res://sounds/click.ogg', 'sounds/click.ogg', 'click.ogg']
                (root / 'check.gd').write_text(repr(paths + unrelated))
            tool = pathlib.Path(__file__).resolve().parents[1] / "arcade" / "prepare-audio.py"
            subprocess.run([sys.executable, str(tool), directory], check=True)
            for root in pathlib.Path(directory).iterdir():
                with self.subTest(game=root.name):
                    self.assertEqual((root / 'check.gd').read_text(),
                                     repr([s[:-4] + '.wav' for s in paths] + unrelated))

    def test_preexisting_wave_is_never_overwritten(self):
        with tempfile.TemporaryDirectory() as directory:
            sounds = pathlib.Path(directory) / 'farm' / 'sounds'
            sounds.mkdir(parents=True)
            source = sounds / 'click.ogg'
            target = sounds / 'click.wav'
            subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-f', 'lavfi',
                            '-i', 'sine=duration=0.1', '-c:a', 'libvorbis', str(source)], check=True)
            original = source.read_bytes()
            target.write_bytes(b'previous asset')
            tool = pathlib.Path(__file__).resolve().parents[1] / "arcade" / "prepare-audio.py"
            result = subprocess.run([sys.executable, str(tool), directory], capture_output=True)
            self.assertNotEqual(result.returncode, 0)
            self.assertEqual(target.read_bytes(), b'previous asset')
            self.assertEqual(source.read_bytes(), original)

if __name__ == '__main__':
    unittest.main()
