import re
from collections.abc import Callable, Iterable
from dataclasses import dataclass
from pathlib import Path

from tools.harness import protocol
from tools.project import Target
from tools.report import ToolError

SUITES = Path(__file__).with_name("suites")
TARGET_PREFIX = re.compile(r"^(?:(modern|legacy|fabric|forge|neoforge)|(>=|<)(\d+(?:\.\d+)+)):\s*")
SCENE = "scene"
HEIGHT_POSITIONS = {"fill": (3, 6), "setblock": (3,), "tp": (4,), "summon": (4,)}
OLD_GROUND_OFFSET = 64
CUSTOM_NAME = re.compile(r'\bCustomName:("(?:[^"\\]|\\.)*")')

Rewrite = Callable[[str], str | None]


@dataclass(frozen=True)
class Rule:
    applies: Callable[[Target], bool]
    rewrite: Rewrite


def suite_file(name_or_path: str) -> Path:
    given = Path(name_or_path)
    if given.name != name_or_path:
        if given.suffix == ".txt" and given.is_file():
            return given.resolve()
        raise ToolError(f"no suite file {name_or_path}")
    file = SUITES / f"{name_or_path.removesuffix('.txt')}.txt"
    if not file.is_file():
        raise ToolError(f"no suite {name_or_path}; the suites are: {' '.join(sorted(suite.stem for suite in SUITES.glob('*.txt')))}")
    return file


def scene_file(target: Target) -> Path:
    return SUITES / ("scene-legacy.txt" if target.legacy else "scene-modern.txt")


def for_target(line: str, target: Target) -> str | None:
    while prefix := TARGET_PREFIX.match(line):
        build_or_loader, comparison, minecraft = prefix.groups()
        if minecraft:
            runs = target.at_least(minecraft) == (comparison == ">=")
        else:
            runs = build_or_loader in (target.loader, "legacy" if target.legacy else "modern")
        if not runs:
            return None
        line = line[prefix.end() :]
    return line


def legacy_click(line: str) -> str:
    return re.sub(r"^ui realclick\b", "ui click", line)


def entity_ids_of_1_12(line: str) -> str | None:
    if line.startswith("run achievement "):
        return None
    line = re.sub(r"\b(type=!?)([A-Z]\w*)", lambda match: match.group(1) + entity_id(match.group(2)), line)
    return re.sub(r"^(run summon )([A-Z]\w*)", lambda match: f"{match.group(1)}minecraft:{entity_id(match.group(2))}", line)


def entity_id(name: str) -> str:
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


def move_scene_up(line: str) -> str:
    words = line.split(" ")
    if words[0] != "run" or len(words) < 5:
        return line
    for position in HEIGHT_POSITIONS.get(words[1], ()):
        try:
            height = float(words[position])
        except (IndexError, ValueError):
            continue
        if -OLD_GROUND_OFFSET <= height < 0:
            words[position] = f"{height + OLD_GROUND_OFFSET:g}"
    return " ".join(words)


# A modern game runs the command at the world spawn, which a flat world before 1.18 puts far from the scene at 0,0.
def tp_from_player(line: str) -> str:
    return re.sub(r"^run tp @p ~ ~ ~ ", "run execute as @p at @p run tp @p ~ ~ ~ ", line)


def single_quoted(text: str) -> str:
    return "'" + text.replace("\\", "\\\\").replace("'", "\\'") + "'"


def custom_name_as_json(line: str) -> str:
    if not line.startswith("run "):
        return line
    return CUSTOM_NAME.sub(lambda match: f"CustomName:{single_quoted(match.group(1))}", line)


RULES = (
    Rule(lambda target: target.legacy, legacy_click),
    Rule(lambda target: target.legacy and target.at_least("1.12"), entity_ids_of_1_12),
    Rule(lambda target: not target.legacy and not target.at_least("1.21.5"), custom_name_as_json),
    Rule(lambda target: not target.legacy and not target.at_least("1.18"), move_scene_up),
    Rule(lambda target: not target.legacy and not target.at_least("1.18"), tp_from_player),
)


def rewritten(line: str | None, rewrites: Iterable[Rewrite]) -> str | None:
    for rewrite in rewrites:
        if line is None:
            break
        line = rewrite(line)
    return line


def compose(lines: Iterable[str], target: Target) -> list[str]:
    rewrites = [rule.rewrite for rule in RULES if rule.applies(target)]
    commands = []
    for line in lines:
        command = rewritten(for_target(line, target), rewrites)
        if command is None:
            continue
        if command.strip() == protocol.QUIT:
            commands.append(protocol.HOOKS)
        commands.append(command)
    return commands


def with_scene(lines: Iterable[str], target: Target) -> list[str]:
    expanded = []
    for line in lines:
        if (for_target(line, target) or "").strip() == SCENE:
            expanded += scene_file(target).read_text(encoding="utf-8").splitlines()
        else:
            expanded.append(line)
    return expanded


def commands_of(suite: Path, target: Target) -> list[str]:
    return compose(with_scene(suite.read_text(encoding="utf-8").splitlines(), target), target)


def wait_ticks(commands: Iterable[str]) -> int:
    return sum(int(word[1]) for word in (command.split() for command in commands) if len(word) == 2 and word[0] == "wait" and word[1].isdigit())
