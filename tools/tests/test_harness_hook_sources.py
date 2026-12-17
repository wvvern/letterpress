import re
import unittest
from pathlib import Path

from tools import project
from tools.harness import protocol, verdict
from tools.project import Target

SOURCE_FOLDERS = ("core/src/main", "core/src/harness", "modern/*/src", "legacy/src", "legacy/versions/*/src")
HOOK_RAN = re.compile(r'\bhookRan\((\w+|"\w+")\)')
CONSTANT = re.compile(r'\b(\w+) = "(\w+)"[;,]')
FAMILIES_OF_WHOLE_FILE = re.compile(r"^//\? if (\w+(?: \|\| \w+)*) \{$", re.MULTILINE)
FIRST_VERSION_OF_WHOLE_FILE = re.compile(r"\Apackage .*;\n\n//\? if >=([\d.]+) \{\n")
EVERY_KIND_OF_RUN = [protocol.WORLD, protocol.FONT, verdict.DEBUG_SCREEN_KEY]


def counters_of(java: str, constants: dict[str, str]) -> set[str]:
    counters = set()
    for argument in HOOK_RAN.findall(java):
        if argument.startswith('"'):
            counters.add(argument.strip('"'))
        elif argument in constants:
            counters.add(constants[argument])
    return counters


def compiles_for(source: Path, java: str, target: Target) -> bool:
    build, folder, version, *_ = source.relative_to(project.ROOT).parts
    if build == "core":
        return True
    if build == "legacy":
        return target.legacy and (folder != "versions" or version == target.node)
    families = FAMILIES_OF_WHOLE_FILE.search(java)
    in_a_family = families is None or any(target.in_glyph_family(family) for family in families.group(1).split(" || "))
    first = FIRST_VERSION_OF_WHOLE_FILE.search(java)
    new_enough = first is None or target.at_least(first.group(1))
    return not target.legacy and folder in ("common", target.loader) and in_a_family and new_enough


class CountedHooksTest(unittest.TestCase):
    def test_each_target_requires_the_hooks_that_its_sources_count(self):
        sources = [source for folders in SOURCE_FOLDERS for folder in project.ROOT.glob(folders) for source in folder.rglob("*.java")]
        texts = {source: source.read_text(encoding="utf-8") for source in sources}
        constants = {name: value for java in texts.values() for name, value in CONSTANT.findall(java)}
        counting = [(source, java) for source, java in texts.items() if counters_of(java, constants)]
        self.assertTrue(counting)
        for target in project.targets():
            counted = set().union(*(counters_of(java, constants) for source, java in counting if compiles_for(source, java, target)))
            self.assertEqual(counted, set(verdict.required_hooks(target, EVERY_KIND_OF_RUN)), target.name)
