"""Интерфейс книги без запуска игры. Передайте jar JustQuests аргументом или через JUSTQUESTS_JAR."""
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
ASSETS = ROOT / "src/main/resources/assets"
PIN = ROOT.parents[1] / "packs/the-long-road/pack/mods/justquests.pw.toml"
justquests = os.getenv("JUSTQUESTS_JAR")

# Экраны книги, сообщения игроку и подписи целей, которые встречаются в сборке.
GROUPS = (
    "book", "team", "hud", "popup", "complete", "reset", "accept", "abandon",
    "autoaccept", "unlocked", "rewards", "reward", "submit", "progress", "error", "time",
)
PREFIXES = tuple(f"justquests.{group}." for group in GROUPS)
EXTRA = {"key.justquests.open", "key.justquests.hud"} | {
    "justquests." + suffix for suffix in (
        "unlocked", "another_player", "category.team", "dimension.minecraft.overworld",
        "dimension.minecraft.the_nether", "dimension.minecraft.the_end",
        "goal.advancement", "goal.dimension", "goal.any", "goal.distinct", "goal.or",
        "goal.have", "goal.have_count", "goal.submit", "goal.submit_count",
        "goal.stat", "goal.stat_count", "goal.stat_blocks", "goal.stat_count_blocks",
        "goal.stat_minutes", "goal.stat_count_minutes",
        "badges.show_set", "badges.show_none", "badges.not_earned", "badges.unknown",
    )
}
# В 0.6.6 подстановки — %s, буквальный процент — %%. Одиночный % тоже ловим.
TOKENS = re.compile(
    r"%s|%%|%|§.|^ +|<[a-z]+>|/team\b|"
    r"/quest (?:claim|autoaccept (?:on|off)|team(?: (?:create|invite|leave))?)\b"
)


def unique(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"Повтор ключа {key}")
        result[key] = value
    return result


class JustQuestsUI(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        if not justquests:
            raise unittest.SkipTest("Укажите JUSTQUESTS_JAR или передайте путь к jar")
        with PIN.open("rb") as stream:
            pin = tomllib.load(stream)["download"]
        if hashlib.new(pin["hash-format"], Path(justquests).read_bytes()).hexdigest() != pin["hash"]:
            raise ValueError("Jar не соответствует версии JustQuests в The Long Road")
        with ZipFile(justquests) as jar:
            cls.en = json.loads(jar.read("assets/justquests/lang/en_us.json"), object_pairs_hook=unique)
        path = ASSETS / "justquests/lang/ru_ru.json"
        raw = path.read_bytes() if path.exists() else b"{}"
        if b"\r" in raw:
            raise ValueError("Нужны переводы строк LF")
        cls.ru = json.loads(raw.decode("utf-8"), object_pairs_hook=unique)

    def test_player_keys(self):
        required = {key for key in self.en if key.startswith(PREFIXES)} | EXTRA
        self.assertEqual(self.ru.keys(), required)
        self.assertFalse(self.ru.keys() - self.en.keys())
        for key, text in self.ru.items():
            self.assertIsInstance(text, str, key)
            self.assertTrue(text.strip(), key)

    def test_parameters_and_formatting(self):
        for key, text in self.ru.items():
            with self.subTest(key=key):
                self.assertEqual(TOKENS.findall(text), TOKENS.findall(self.en[key]))

    def test_book_actions(self):
        for action in ("title", "by_category", "by_status", "accept", "accept_all",
                       "abandon", "abandon_confirm", "claim", "pick", "hint.pin", "hint.unpin"):
            key = f"justquests.book.{action}"
            with self.subTest(key=key):
                self.assertRegex(self.ru.get(key, self.en[key]), "[А-Яа-яЁё]")

    def test_sbs_keys_are_separate(self):
        sbs = json.loads((ASSETS / "sbs_core/lang/ru_ru.json").read_text("utf-8"), object_pairs_hook=unique)
        self.assertFalse(self.ru.keys() & sbs.keys())
        for era in range(10):
            self.assertIn(f"justquests.category.era_{era}", sbs)


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        justquests = Path(sys.argv.pop(1))
    if not justquests:
        raise SystemExit("Нужен путь к jar JustQuests")
    unittest.main()
