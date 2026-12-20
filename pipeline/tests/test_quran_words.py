"""Tests of the index of the Quran read word by word (pipeline/audio/quran_words.py)."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "audio"))

from quran_words import index_bytes, word_file  # noqa: E402


def test_sizes_take_three_bytes_each():
    assert index_bytes([1, 0, 70_000]) == b"\x00\x00\x01\x00\x00\x00\x01\x11\x70"


def test_file_names_of_the_source():
    assert word_file(2, 80, 5) == "002_080_005.mp3"
