"""Сверка с закреплённым jar Core RPG без запуска игры."""
import hashlib
import json
import os
from pathlib import Path
import re
import sys
import tomllib
import unittest
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
LANG = "assets/corerpg_quests/lang/"
DEFAULT_PIN = ROOT.parents[1] / "packs/the-long-road/pack/mods/core-rpg-quests-engine.pw.toml"
PIN = Path(os.getenv("CORERPG_QUESTS_PIN", DEFAULT_PIN))
core_jar = os.getenv("CORERPG_QUESTS_JAR")
TOKENS = re.compile(r"%%|%s|%|\{[^}]+\}|&[0-9a-fklmnor]|§.")


def unique(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"Повтор ключа {key}")
        result[key] = value
    return result


class QuestResources(unittest.TestCase):
    def test_old_book_removed(self):
        self.assertFalse((RES / "assets/justquests/lang/ru_ru.json").exists())
        for path in [RES / "fabric.mod.json", *(RES / "assets/sbs_core/lang").glob("*.json")]:
            with self.subTest(path=path):
                self.assertNotIn("justquests", path.read_text("utf-8").lower())

    def test_player_labels(self):
        ru = json.loads((RES / LANG / "ru_ru.json").read_text("utf-8"), object_pairs_hook=unique)
        labels = {
            "key.corerpg_quests.open_book": "Открыть книгу заданий",
            "key.corerpg_quests.team": "Открыть экран партии",
            "corerpg_quests.gui.team.create.button": "Создать",
            "corerpg_quests.gui.team": "Партия",
            "corerpg_quests.task.check": "Отметить",
            "corerpg_quests.gui.rewards": "Награды",
            "corerpg_quests.chapter": "Глава",
            "corerpg_quests.quest": "Задание",
        }
        for key, label in labels.items():
            with self.subTest(key=key):
                self.assertEqual(ru[key], label)


class CoreRpgUI(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if not core_jar:
            raise unittest.SkipTest("Передайте jar Core RPG аргументом или через CORERPG_QUESTS_JAR")
        with PIN.open("rb") as stream:
            pin = tomllib.load(stream)["download"]
        if hashlib.new(pin["hash-format"], Path(core_jar).read_bytes()).hexdigest() != pin["hash"]:
            raise ValueError("Jar не соответствует версии Core RPG в The Long Road")
        with ZipFile(core_jar) as jar:
            cls.en = json.loads(jar.read(LANG + "en_us.json"), object_pairs_hook=unique)
            cls.builtin = {}
            if LANG + "ru_ru.json" in jar.namelist():
                cls.builtin = json.loads(jar.read(LANG + "ru_ru.json"), object_pairs_hook=unique)
        cls.ru = json.loads((RES / LANG / "ru_ru.json").read_text("utf-8"), object_pairs_hook=unique)

    def test_all_keys(self):
        self.assertFalse(self.ru.keys() & self.builtin.keys())
        self.assertSetEqual(set(self.en), self.ru.keys() | self.builtin.keys())

    def test_parameters_and_formatting(self):
        for key, value in self.ru.items():
            with self.subTest(key=key):
                self.assertIsInstance(value, str)
                self.assertTrue(value.strip())
                if re.search("[a-zA-Z]{2}", self.en[key]):
                    self.assertRegex(value, "[А-Яа-яЁё]")
                self.assertEqual(TOKENS.findall(value), TOKENS.findall(self.en[key]))


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        core_jar = sys.argv.pop(1)
    if not core_jar:
        raise SystemExit("Нужен путь к jar Core RPG")
    unittest.main()
