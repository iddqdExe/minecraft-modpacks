"""Контракт Enderite в The Long Road. Необязательный аргумент — каталог проверяемых jar."""
import hashlib
import json
from pathlib import Path
import sys
import tomllib
import unittest
from zipfile import ZipFile


PACK = Path(__file__).resolve().parents[2] / "packs/the-long-road/pack"
JARS = None
ENDERITE = "enderite-mod"
ARCHITECTURY = "architectury-api"
PINS = {
    ENDERITE: ("6lvRWqbA", "sqP6z7QR", "enderitemod-fabric-26.3-1.10.0.jar",
               "b729c11302186f620c17c89051963041bb5ef61f87f72b7e8a3a691dad65e893"
               "8d7afd0298afef4f8c48b8f549a0bad5cc2705631c932d8bb3da22795a692d47"),
    ARCHITECTURY: ("lhGA9TYQ", "BqvOgTp1", "architectury-fabric-22.1.7.jar",
                  "fb3f351c63ce6dea91b71b596a63a540e72c964522d537af1ca0f12ca09e57d0"
                  "6d418f9d89463cc5042ad0f6ec4ca9db07dae9f1225928ebdb1669d7bb902bdb"),
}


def read(path):
    return tomllib.loads(path.read_text(encoding="utf-8"))


class Enderite(unittest.TestCase):
    def test_modrinth(self):
        projects = []
        for path in (PACK / "mods").glob("*.pw.toml"):
            projects.append(read(path).get("update", {}).get("modrinth", {}).get("mod-id"))
        for project in ("P7dR8mSH", "9s6osm5g", "lhGA9TYQ", "6lvRWqbA"):
            with self.subTest(project=project):
                self.assertEqual(projects.count(project), 1)
        for slug, (project, version, name, digest) in PINS.items():
            with self.subTest(slug=slug):
                meta = read(PACK / f"mods/{slug}.pw.toml")
                self.assertEqual(meta["side"], "both")
                self.assertEqual(meta["filename"], name)
                self.assertEqual(meta["update"]["modrinth"], {"mod-id": project, "version": version})
                url = f"https://cdn.modrinth.com/data/{project}/versions/{version}/{name}"
                self.assertEqual(meta["download"], {"url": url, "hash-format": "sha512", "hash": digest})

    def test_index(self):
        index = PACK / "index.toml"
        self.assertEqual(read(PACK / "pack.toml")["index"]["hash"], hashlib.sha256(index.read_bytes()).hexdigest())
        entries = read(index)["files"]
        for slug in PINS:
            name = f"mods/{slug}.pw.toml"
            with self.subTest(name=name):
                matches = [row for row in entries if row["file"] == name]
                self.assertEqual(len(matches), 1)
                self.assertTrue(matches[0]["metafile"])
                self.assertEqual(matches[0]["hash"], hashlib.sha256((PACK / name).read_bytes()).hexdigest())


class Archives(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if JARS is None:
            raise unittest.SkipTest("Передайте каталог с jar Enderite и Architectury")
        for _, _, name, digest in PINS.values():
            if hashlib.sha512((JARS / name).read_bytes()).hexdigest() != digest:
                raise AssertionError(f"SHA-512 не совпал для {name}")

    def test_fabric(self):
        for slug, mod, version in ((ENDERITE, "enderitemod", "1.10.0"), (ARCHITECTURY, "architectury", "22.1.7")):
            with ZipFile(JARS / PINS[slug][2]) as jar:
                meta = json.loads(jar.read("fabric.mod.json"))
                self.assertEqual((meta["id"], meta["version"], meta["environment"]), (mod, version, "*"))
                if slug == ENDERITE:
                    self.assertEqual(meta["depends"]["architectury"], ">=22.0.4")
                    self.assertEqual(meta["depends"]["fabric-api"], ">=0.162.0+26.3")
                    self.assertEqual(meta["depends"]["cloth-config"], ">=26.3.159")

    def test_processing(self):
        with ZipFile(JARS / PINS[ENDERITE][2]) as jar:
            def recipe(name):
                return json.loads(jar.read(f"data/enderitemod/recipe/enderite_{name}.json"))

            scrap = recipe("scrap")
            self.assertEqual(scrap["type"], "minecraft:blasting")
            self.assertEqual(scrap["ingredient"], "enderitemod:cracked_enderite_ore")
            self.assertEqual(scrap["result"]["id"], "enderitemod:enderite_scrap")
            ingot = recipe("ingot_from_scrap")
            self.assertCountEqual(ingot["ingredients"], ["enderitemod:enderite_scrap", "minecraft:diamond"] * 4)
            self.assertEqual(ingot["result"], {"id": "enderitemod:enderite_ingot", "count": 1})
            self.assertEqual(recipe("ingot_from_block")["result"]["count"], 9)
            for item in ("pickaxe", "axe", "hoe", "shovel", "sword", "spear", "helmet",
                         "chestplate", "leggings", "boots", "horse_armor", "nautilus_armor"):
                with self.subTest(item=item):
                    upgrade = recipe(item)
                    self.assertEqual(upgrade["type"], "minecraft:smithing_transform")
                    self.assertEqual(upgrade["template"], "enderitemod:enderite_upgrade_smithing_template")
                    self.assertEqual(upgrade["base"], f"minecraft:netherite_{item}")
                    self.assertEqual(upgrade["addition"], "enderitemod:enderite_ingot")
                    self.assertEqual(upgrade["result"]["id"], f"enderitemod:enderite_{item}")


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        JARS = Path(sys.argv.pop(1))
    unittest.main()
