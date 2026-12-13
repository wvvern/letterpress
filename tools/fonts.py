from pathlib import PurePosixPath
from typing import IO

SUFFIXES = frozenset((".ttf", ".otf", ".ttc", ".otc", ".woff", ".woff2", ".pfa", ".pfb", ".dfont", ".fon", ".bdf", ".pcf", ".eot"))
SFNT = (b"\x00\x01\x00\x00", b"OTTO", b"true", b"typ1", b"ttcf")
WOFF = (b"wOFF", b"wOF2")
TYPE_1_TEXT = (b"%!PS-AdobeFont", b"%!FontType1")
BDF = b"STARTFONT "
PCF = b"\x01fcp"
HEADS = (*SFNT, *WOFF, *TYPE_1_TEXT, BDF, PCF)
HEAD_SIZE = 16
REASON = "ships no font files (docs/fonts.md)"


def named_as_font(name: str) -> bool:
    return PurePosixPath(name).suffix.lower() in SUFFIXES


def starts_as_type_1_binary(head: bytes) -> bool:
    return head[:2] == b"\x80\x01" and head[6:8] == b"%!"


def starts_as_font(head: bytes) -> bool:
    return head.startswith(HEADS) or starts_as_type_1_binary(head)


def is_font(name: str, content: IO[bytes]) -> bool:
    return named_as_font(name) or starts_as_font(content.read(HEAD_SIZE))
