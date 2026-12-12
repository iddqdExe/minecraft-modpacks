"""Проверка закреплённого релиза Stellarity без сети и без jar в репозитории."""

import hashlib
import tomllib
import unittest
from pathlib import Path


PACK = Path(__file__).resolve().parents[2] / "packs/the-long-road/pack"
META = "mods/stellarity.pw.toml"
PROJECT = "bZgeDzN8"
VERSION = "WBiwFsvZ"
JAR = "Stellarity-6.0.1.jar"
SHA512 = (
    "77cc4ce50313f9051ddbfad5a9062b98edb4d596dba222c9c4df4a88ebcb68b0"
    "8b5fa709432c6df44359e381568c7cb1c7cc8208983c772fb6182aa9443e33d1"
)


def read(name):
    with (PACK / name).open("rb") as stream:
        return tomllib.load(stream)


class StellarityTest(unittest.TestCase):
    def test_release(self):
        self.assertTrue((PACK / META).is_file(), META)
        mod = read(META)
        self.assertEqual(mod["filename"], JAR)
        self.assertEqual(mod["side"], "both")  # В jar входят и клиентские ресурсы.
        self.assertEqual(mod["update"]["modrinth"], {"mod-id": PROJECT, "version": VERSION})
        self.assertEqual(mod["download"], {
            "url": f"https://cdn.modrinth.com/data/{PROJECT}/versions/{VERSION}/{JAR}",
            "hash-format": "sha512",
            "hash": SHA512,
        })

    def test_single_package(self):
        matches = []
        for path in PACK.rglob("*.pw.toml"):
            spec = read(path)
            project = spec.get("update", {}).get("modrinth", {}).get("mod-id")
            # Nullscape из общей основы задаёт те же ресурсы генерации Энда.
            self.assertNotEqual(project, "LPjGiSO4", str(path))
            names = (path.name, spec["name"], spec["filename"], spec["download"].get("url", ""))
            if project == PROJECT or any("stellarity" in name.lower() for name in names):
                matches.append(path.relative_to(PACK).as_posix())
        self.assertEqual(matches, [META])

    def test_packwiz_hashes(self):
        index = read("pack.toml")["index"]
        self.assertEqual(index["hash"], hashlib.sha256((PACK / index["file"]).read_bytes()).hexdigest())
        entries = [e for e in read(index["file"])["files"] if e["file"] == META]
        self.assertEqual(len(entries), 1)
        self.assertTrue(entries[0]["metafile"])
        self.assertEqual(entries[0]["hash"], hashlib.sha256((PACK / META).read_bytes()).hexdigest())


if __name__ == "__main__":
    unittest.main()
