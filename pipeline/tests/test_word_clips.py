"""Tests of the choice of the words kept around a word (pipeline/audio/pack_words.py)."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "audio"))

from pack_words import context_range  # noqa: E402

VERSE = [[p, (p - 1) * 1000, p * 1000] for p in range(1, 8)]


def test_two_words_before_and_one_after():
    assert context_range(VERSE, 3, pause_after=False) == (1, 4)


def test_start_and_end_of_the_verse():
    assert context_range(VERSE, 0, pause_after=False) == (0, 1)
    assert context_range(VERSE, 1, pause_after=False) == (0, 2)
    assert context_range(VERSE, 6, pause_after=False) == (4, 6)


def test_nothing_after_a_pause():
    assert context_range(VERSE, 3, pause_after=True) == (1, 3)


def test_only_one_word_before_when_they_are_very_stretched():
    stretched = [[1, 0, 5000], [2, 5000, 8000], [3, 8000, 9000], [4, 9000, 10000]]
    assert context_range(stretched, 2, pause_after=False) == (1, 3)
