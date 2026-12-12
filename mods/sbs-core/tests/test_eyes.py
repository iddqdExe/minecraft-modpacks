"""Проверка контракта данных без запуска игры. Аргумент — путь к закреплённому jar End Remastered."""
import json
import os
from pathlib import Path
import re
import sys
import unittest
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "src/main/resources/data/sbs_core"
GRANTS = DATA / "function/eyes/grant"
TRIALS = DATA / "advancement/eyes"
REQUIRED = {"aether_ii", "mekanism", "endrem", "sbs_core"}
BOSSES = {"wither_eye", "guardian_eye", "magical_eye", "exotic_eye"}
OPTIONAL = {"corrupted_eye": "oritech", "cryptic_eye": "powah", "evil_eye": "create"}
endrem = os.getenv("ENDREM_JAR")


class Eyes(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if not endrem:
            raise unittest.SkipTest("Укажите файл End Remastered через ENDREM_JAR или аргумент скрипта")
        with ZipFile(endrem) as jar:
            cls.eyes = {Path(p).stem for p in jar.namelist()
                        if p.startswith("assets/endrem/items/") and p.endswith("_eye.json")}

    def test_api(self):
        self.assertEqual(len(self.eyes), 16)
        self.assertEqual({p.stem for p in GRANTS.glob("*.mcfunction")}, self.eyes - {"exotic_eye"})
        for eye in self.eyes - {"exotic_eye"}:
            body = (GRANTS / f"{eye}.mcfunction").read_text(encoding="utf-8")
            self.assertIn(f'id:"{eye}"', body)
            self.assertIn("if score #enabled tlr_eyes matches 1", body)
            self.assertIn("if entity @s[type=minecraft:player]", body)

    def test_trials(self):
        self.assertEqual({p.stem for p in TRIALS.glob("*.json")}, self.eyes - BOSSES)
        for path in TRIALS.glob("*.json"):
            trial = json.loads(path.read_text(encoding="utf-8"))
            self.assertEqual(trial["rewards"], {"function": f"sbs_core:eyes/grant/{path.stem}"})
            self.assertEqual(len(trial["criteria"]), 1, path)
            trigger = trial["criteria"]["trial"]["trigger"]
            self.assertIn(trigger, {"minecraft:" + name for name in (
                "recipe_crafted", "placed_block", "brewed_potion", "cured_zombie_villager",
                "player_killed_entity", "construct_beacon", "target_hit")}, path)

    def test_gate(self):
        for path in [DATA / "predicate/eyes/enabled.json", *TRIALS.glob("*.json")]:
            condition, = json.loads(path.read_text(encoding="utf-8"))["fabric:load_conditions"]
            self.assertEqual(condition["condition"], "fabric:all_mods_loaded")
            expected = REQUIRED | ({OPTIONAL[path.stem]} if path.stem in OPTIONAL else set())
            self.assertEqual(set(condition["values"]), expected, path)

    def test_goals(self):
        text = (ROOT / "EYES.md").read_text(encoding="utf-8")
        rows = re.findall(r"^\| `([a-z_]+_eye)` \|", text, re.MULTILINE)
        self.assertCountEqual(rows, self.eyes - BOSSES)


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        endrem = Path(sys.argv.pop(1))
    if not endrem:
        raise SystemExit("Нужен путь к jar End Remastered")
    unittest.main()
