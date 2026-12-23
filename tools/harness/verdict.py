import re
from collections.abc import Callable, Iterable
from dataclasses import dataclass

from tools import project
from tools.harness import protocol
from tools.project import Target

DEATH = re.compile(r"\[CHAT\] ((?:Player\d+|Dev) (?!has (?:made|just earned|reached|completed) ).*)")
REJECTED_COMMAND = re.compile(r"^.*<--\[HERE\]\s*$", re.MULTILINE)
REJECTED_LEGACY_COMMAND = re.compile(
    r"\[CHAT\] (Unknown command\. Try /help for a list of commands|Usage: /.*|Invalid command syntax|'.*' is not (?:a valid \w+|true or false))"
)
FONT_COMMANDS = (protocol.FONT, protocol.LAYER)
DEBUG_SCREEN_KEY = "key F3"


@dataclass(frozen=True)
class RequiredHook:
    counter: str
    targets: Callable[[Target], bool]
    in_runs_with: tuple[str, ...] = ()
    and_with: tuple[str, ...] = ()


def every_target(target: Target) -> bool:
    return True


def legacy(target: Target) -> bool:
    return target.legacy


def unbaked_glyph(target: Target) -> bool:
    return target.in_glyph_family("unbaked_glyph")


def debug_scale(target: Target) -> bool:
    return target.at_least("26.3")


def raw_glyph(target: Target) -> bool:
    return target.in_glyph_family("raw_glyph")


def sheet_glyph(target: Target) -> bool:
    return target.in_glyph_family("sheet_glyph") or target.in_glyph_family("sheet_glyph_gpu")


def raw_or_sheet_glyph(target: Target) -> bool:
    return raw_glyph(target) or sheet_glyph(target)


def modern(target: Target) -> bool:
    return not target.legacy


REQUIRED_HOOKS = (
    RequiredHook("mouseGrab", every_target, in_runs_with=(protocol.WORLD,)),
    RequiredHook("provider", modern),
    RequiredHook("select", unbaked_glyph),
    RequiredHook("glyph", modern, in_runs_with=FONT_COMMANDS),
    RequiredHook("debug_scale", debug_scale, in_runs_with=(DEBUG_SCREEN_KEY,)),
    RequiredHook("space", raw_glyph, in_runs_with=FONT_COMMANDS),
    RequiredHook("obfuscate", raw_or_sheet_glyph, in_runs_with=FONT_COMMANDS, and_with=(protocol.WORLD,)),
    RequiredHook("shadow", raw_or_sheet_glyph),
    RequiredHook("blend_on", legacy),
    RequiredHook("blend_off", legacy),
    RequiredHook("alpha_func", legacy),
    RequiredHook("legacy_draw", legacy, in_runs_with=FONT_COMMANDS),
    RequiredHook("legacy_width", legacy, in_runs_with=FONT_COMMANDS),
)


@dataclass(frozen=True)
class Evidence:
    harness_log: list[str]
    game_log: str
    taken_commands: list[str]
    image_sizes: dict[str, tuple[int, int] | None]
    has_config: bool


@dataclass(frozen=True)
class Expectations:
    hooks: tuple[str, ...]
    backend: str = ""
    quilt_loader: bool = False
    release_jar: bool = False


def required_hooks(target: Target, commands: Iterable[str]) -> tuple[str, ...]:
    run = {text for command in commands for text in (command, protocol.verb(command))}
    return tuple(hook.counter for hook in REQUIRED_HOOKS if hook.targets(target) and runs_it(hook, run))


def runs_it(hook: RequiredHook, run: set[str]) -> bool:
    return (not hook.in_runs_with or bool(run.intersection(hook.in_runs_with))) and (not hook.and_with or bool(run.intersection(hook.and_with)))


def judge(evidence: Evidence, expected: Expectations) -> list[str]:
    failures = unfinished_run_failures(evidence)
    failures += game_log_failures(evidence.game_log, expected)
    failures += [f"harness error: {line}" for line in protocol.errors(evidence.harness_log)]
    failures += hook_failures(evidence.harness_log, expected.hooks)
    failures += image_failures(evidence)
    failures += frame_compare_failures(evidence)
    return failures


def unfinished_run_failures(evidence: Evidence) -> list[str]:
    failures = []
    if not evidence.has_config:
        failures.append("missing config/letterpress/config.json in run directory")
    if not protocol.ran_quit(evidence.harness_log):
        failures.append("game did not reach quit command")
    return failures


def game_log_failures(game: str, expected: Expectations) -> list[str]:
    failures = []
    if expected.backend and not re.search(rf"(?i)Using graphics backend {expected.backend}\b", game):
        failures.append(f"game log missing 'Using graphics backend {expected.backend}'")
    if expected.quilt_loader and not re.search(r"with Quilt Loader \d", game):
        failures.append("game log missing Quilt Loader version line")
    if expected.release_jar and not re.search(rf"<mods>[\\/]{project.ARCHIVE}-fabric-\S+\.jar", game):
        failures.append("game log mod table missing Letterpress release jar")
    if "Letterpress ready" not in game:
        failures.append("game log missing 'Letterpress ready'")
    if "Blur backdrop unavailable" in game:
        failures.append("settings UI blur backdrop fell back to opaque")
    rejected = REJECTED_COMMAND.findall(game) + REJECTED_LEGACY_COMMAND.findall(game)
    failures += [f"game rejected command: {line.strip()}" for line in rejected]
    failures += [f"player died: {message}" for message in dict.fromkeys(DEATH.findall(game))]
    return failures


def hook_failures(log: list[str], hooks: tuple[str, ...]) -> list[str]:
    lines = protocol.hook_lines(log)
    if not lines:
        return ["harness log missing hooks line"]
    return [f"hook {hook} did not run: {line}" for line in lines for hook in hooks if not protocol.hook_ran(line, hook)]


def size_text(size: tuple[int, int] | None) -> str:
    return f"{size[0]} x {size[1]}" if size else "not a PNG"


def image_failures(evidence: Evidence) -> list[str]:
    failures = []
    for command in evidence.taken_commands:
        image = protocol.image_of(command)
        if image is None:
            continue
        if image not in evidence.image_sizes:
            failures.append(f"no image for: {command}")
            continue
        size = evidence.image_sizes[image]
        if size != protocol.WINDOW_SIZE:
            failures.append(f"{image} is {size_text(size)}, expected {size_text(protocol.WINDOW_SIZE)}")
    return failures


def frame_compare_failures(evidence: Evidence) -> list[str]:
    verbs = [protocol.verb(command) for command in evidence.taken_commands]
    failures = []
    for compare in protocol.FRAME_COMPARES:
        ran = verbs.count(compare)
        logged = protocol.frame_compare_results(evidence.harness_log, compare)
        if logged < ran:
            failures.append(f"{ran} {compare} commands gave only {logged} results")
    return failures
