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

if __name__ == '__main__':
    unittest.main()
