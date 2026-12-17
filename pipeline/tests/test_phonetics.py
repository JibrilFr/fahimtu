"""Tests of the phonetic transcription (pipeline/phonetics.py)."""

import pytest

from phonetics import transcribe

CASES = [
    # (Arabic, French style, academic style)
    ("قَلْب", "qalb", "qalb"),
    ("قُلُوب", "qouloûb", "qulūb"),
    ("شَمْس", "chams", "šams"),
    ("خَيْر", "khayr", "ḫayr"),
    ("الشَّمْس", "ach-chams", "aš-šams"),
    ("القَمَر", "al-qamar", "al-qamar"),
    ("رَحِيم", "rahîm", "raḥīm"),
    ("رَحْمَة", "rahma", "raḥma"),
    ("رَحْمٰن", "rahmân", "raḥmān"),
    ("قالَ", "qâla", "qāla"),
    ("يَوْم", "yawm", "yawm"),
    ("دُنْيا", "dounyâ", "dunyā"),
    ("عِلْم", "‘ilm", "ʿilm"),
    ("اللَّه", "Allâh", "Allāh"),
    ("\u0627\u0644\u0644\u0651\u064e\u0647", "Allâh", "Allāh"),
    ("مِن", "min", "min"),
    ("فِي", "fî", "fī"),
    ("الَّذِي", "alladhî", "allaḏī"),
    ("سَأَلَ", "sa'ala", "saʾala"),
    ("عَظِيم", "‘adhîm", "ʿaẓīm"),
    ("كِتاب", "kitâb", "kitāb"),
    ("أَرْض", "ard", "arḍ"),
    ("سَماء", "samâ'", "samāʾ"),
    ("مَآب", "ma'âb", "maʾāb"),
    ("شَىْء", "chay'", "šayʾ"),
    ("خِزْى", "khizy", "ḫizy"),
    ("هُدًى", "houdan", "hudan"),
    ("ـهُمْ", "houm", "hum"),
    ("اسْم", "ism", "ism"),
    ("رَبّ", "rabb", "rabb"),
    ("مُؤْمِن", "mou'min", "muʾmin"),
    ("عَلَى", "‘alâ", "ʿalā"),
    ("إِنّ", "inn", "inn"),
    ("وَجَدَ", "wadjada", "waǧada"),
    ("ظَلَمَ", "dhalama", "ẓalama"),
    ("دِين", "dîn", "dīn"),
    ("آيَة", "âya", "āya"),
    ("قُرْآن", "qour'ân", "qurʾān"),
    ("بُنَىّ", "bounayy", "bunayy"),
    ("نَبِيّ", "nabî", "nabiyy"),
    ("عَدُوّ", "‘adoû", "ʿaduww"),
    ("حَياة", "hayât", "ḥayāt"),
    ("مُتَّقي", "mouttaqî", "muttaqī"),
    ("صَلاة", "salât", "ṣalāt"),
    ("زَكاة", "zakât", "zakāt"),
    ("أَحَبَّ", "ahabba", "aḥabba"),
    ("أَمّا", "ammâ", "ammā"),
    ("فِى", "fî", "fī"),
    ("اهْتَدَى", "ihtadâ", "ihtadā"),
    ("قُوَّة", "qouwwa", "quwwa"),
    ("مَسْجِد", "masdjid", "masǧid"),
]


@pytest.mark.parametrize(("arabic", "french", "academic"), CASES)
def test_transcribe(arabic, french, academic):
    assert transcribe(arabic, "fr") == french
    assert transcribe(arabic, "acad") == academic


def test_attached_pronoun_tatweel_is_ignored():
    assert transcribe("\u0640\u0647\u064f", "fr") == transcribe("\u0647\u064f", "fr")
