"""Достижения Enderite в sbs-core. Опционально передайте каталог с jar обоих модов."""
import hashlib
import json
from pathlib import Path
import sys
import tomllib
import unittest
from zipfile import ZipFile


CORE = Path(__file__).resolve().parents[2] / "packs/the-long-road/pack/datapacks/sbs-core"
JARS = None
ITEMS = "enderite_advancements"
PAIR = "enderite_stellarity"
SCRAP = "enderite_scrap"
INGOT = "obtain_enderite_ingot"
TRAVEL = "explore_all_end_biomes"
GATEWAY = "minecraft:end/enter_end_gateway"
BIOMES = {
    "theend": "minecraft:the_end",
    "endmidlands": "minecraft:end_midlands",
    "endhighlands": "minecraft:end_highlands",
    "endbarrens": "minecraft:end_barrens",
    "smallendislands": "#stellarity:hallow",
}


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def advancement(layer, name):
    return read(CORE / layer / f"data/enderitemod/advancement/{name}.json")


class Advancements(unittest.TestCase):
    def test_activation(self):
        entries = read(CORE / "pack.mcmeta")["fabric:overlays"]["entries"]
        for layer, mods, names in [
            (ITEMS, ["enderitemod"], [SCRAP, INGOT]),
            (PAIR, ["enderitemod", "stellarity"], [TRAVEL]),
        ]:
            with self.subTest(layer=layer):
                conditions = [e["condition"] for e in entries if e["directory"] == layer]
                self.assertEqual(conditions, [{"condition": "fabric:all_mods_loaded", "values": mods}])
                paths = {f"data/enderitemod/advancement/{name}.json" for name in names}
                self.assertEqual(paths, {p.relative_to(CORE / layer).as_posix()
                                         for p in (CORE / layer).rglob("*") if p.is_file()})
                for path in paths:
                    self.assertEqual(list(CORE.glob(f"**/{path}")), [CORE / layer / path])

    def test_packwiz(self):
        pack = CORE.parents[1]
        index = pack / "index.toml"
        spec = tomllib.loads((pack / "pack.toml").read_text(encoding="utf-8"))
        self.assertEqual(spec["index"]["hash"], hashlib.sha256(index.read_bytes()).hexdigest())
        rows = tomllib.loads(index.read_text(encoding="utf-8"))["files"]
        files = [CORE / "pack.mcmeta", *CORE.glob("enderite_*/data/enderitemod/advancement/*.json")]
        self.assertEqual(len(files), 4)
        for path in files:
            name = path.relative_to(pack).as_posix()
            with self.subTest(path=name):
                self.assertEqual([row["hash"] for row in rows if row["file"] == name],
                                 [hashlib.sha256(path.read_bytes()).hexdigest()])

    def test_inventory(self):
        for name, parent, criterion, item, rewards in [
            (SCRAP, GATEWAY, "unrefinedenderiteobtained", "enderitemod:enderite_scrap",
             ["enderitemod:enderite_scrap", "enderitemod:enderite_ingot_from_scrap"]),
            (INGOT, "enderitemod:enderite_scrap", "obtainenderiteingot", "enderitemod:enderite_ingot",
             ["enderitemod:enderite_block"]),
        ]:
            with self.subTest(name=name):
                data = advancement(ITEMS, name)
                self.assertEqual(data["parent"], parent)
                self.assertEqual(data["criteria"], {criterion: {
                    "trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]},
                }})
                self.assertEqual(data.get("requirements", [[criterion]]), [[criterion]])
                self.assertEqual(data["rewards"], {"recipes": rewards})

    def test_five_visits(self):
        data = advancement(PAIR, TRAVEL)
        self.assertEqual(data["parent"], GATEWAY)
        self.assertEqual(data["display"]["frame"], "challenge")
        self.assertEqual(data["rewards"], {"experience": 500})
        self.assertCountEqual(data["requirements"], [[key] for key in BIOMES])
        self.assertEqual(data["criteria"].keys(), BIOMES.keys())
        for key, biome in BIOMES.items():
            with self.subTest(key=key):
                rule = data["criteria"][key]
                self.assertEqual(rule["trigger"], "minecraft:location")
                player = rule["conditions"]["player"]
                self.assertEqual(player["type"], "minecraft:entity_properties")
                self.assertEqual(player["entity"], "this")
                self.assertEqual(player["predicate"], {"minecraft:location": {"biomes": biome}})


class Archives(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if JARS is None:
            raise unittest.SkipTest("Передайте каталог с jar Enderite и Stellarity")

    def test_recipe_outputs_and_saved_keys(self):
        with ZipFile(JARS / "enderitemod-fabric-26.3-1.10.0.jar") as jar:
            for name in [SCRAP, INGOT, TRAVEL]:
                data = advancement(PAIR if name == TRAVEL else ITEMS, name)
                original = json.loads(jar.read(f"data/enderitemod/advancement/{name}.json"))
                self.assertEqual(data["criteria"].keys(), original["criteria"].keys())
                self.assertEqual(data["parent"], original["parent"])
                for key in ["title", "description"]:
                    self.assertEqual(data["display"][key], original["display"][key])
                for reward in data["rewards"].get("recipes", []):
                    namespace, recipe = reward.split(":")
                    result = json.loads(jar.read(f"data/{namespace}/recipe/{recipe}.json"))["result"]
                    self.assertEqual(result["id"], reward.removesuffix("_from_scrap"))

    def test_stellarity_generator(self):
        with ZipFile(JARS / "Stellarity-6.0.1.jar") as jar:
            dim = json.loads(jar.read("data/minecraft/dimension/the_end.json"))
            rows = dim["generator"]["biome_source"]["biomes"]
            generated = {row["biome"] for row in rows}
            self.assertNotIn("minecraft:small_end_islands", generated)
            tag = json.loads(jar.read("data/stellarity/tags/worldgen/biome/hallow.json"))
            islands = set(tag["values"])
            self.assertEqual(islands, {"stellarity:the_hallow", "stellarity:prismatic_dunes",
                                       "stellarity:hallowed_tundra"})
            self.assertEqual(islands, {row["biome"] for row in rows
                                       if row["parameters"]["continentalness"] == [-1.2, -0.725]})
            self.assertTrue(islands.isdisjoint(BIOMES.values()))
            self.assertTrue(set(BIOMES.values()) - {"#stellarity:hallow"} <= generated)


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        JARS = Path(sys.argv.pop(1))
    unittest.main()
