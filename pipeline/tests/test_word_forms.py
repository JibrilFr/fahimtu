"""Tests of the comparison between a word of the Quran and the base word of the card (pipeline/audio/word_forms.py)."""

import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "audio"))

from word_forms import same_form  # noqa: E402

SAME = [
    # Only the ending changes
    ("رَبِّ", "رَبّ"),
    ("يَوْمًا", "يَوْم"),
    ("ٱللَّهِ", "اللَّه"),
    ("شَيْـًٔا", "شَىْء"),
    ("هُمُ", "هُمْ"),
    # Only the spelling changes
    ("فِى", "فِي"),
    ("كَانَ", "كانَ"),
    ("إِلَّا", "إِلّا"),
    ("رَّحْمَٰنِ", "رَحْمٰن"),
    ("ءَامَنَ", "آمَنَ"),
    ("نَبَإٍ", "نَبَأ"),
    ("حَىِّ", "حَيّ"),
    ("إِسْرَٰٓءِيلَ", "إِسْرائِيل"),
    ("دُّنْيَا", "دُنْيا"),
]

DIFFERENT = [
    ("أَقُولُ", "قالَ"),
    ("يَعْلَمْ", "عَلِمَ"),
    ("سَمَٰوَٰتٍ", "سَماء"),
    ("أُو۟لَآءِ", "ذا"),
    ("خُلِقَ", "خَلَقَ"),
    ("مُشْرِكِينَ", "مُشْرِك"),
]


@pytest.mark.parametrize(("quran_form", "base_word"), SAME)
def test_same_form(quran_form, base_word):
    assert same_form(quran_form, base_word)


@pytest.mark.parametrize(("quran_form", "base_word"), DIFFERENT)
def test_other_form(quran_form, base_word):
    assert not same_form(quran_form, base_word)
