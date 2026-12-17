"""Tests of the French typography of translations (pipeline/typography.py)."""

import pytest

from typography import apostrophes, clean

CLEAN_CASES = [
    ("accomplissent la prière ( As-Ṣalāt ) et qui", "accomplissent la prière (As-Ṣalāt) et qui"),
    (
        'Et parmi les gens, il y a ceux qui disent: "Nous croyons en Allah et au Jour Dernier!" tandis qu’en fait',
        "Et parmi les gens, il y a ceux qui disent : « Nous croyons en Allah et au Jour Dernier ! » tandis qu’en fait",
    ),
    ("acquittez l'aumône (Az- Zakāt) , et inclinez-vous", "acquittez l’aumône (Az- Zakāt), et inclinez-vous"),
    ("en état d''humiliation ! Voilà les 'Âd", "en état d’humiliation\u00a0! Voilà les ’Âd"),
    ("C’est un devoir pour les pieux .", "C’est un devoir pour les pieux."),
    ("qu’ils ne l’empruntent pas .Ils ne croyaient pas", "qu’ils ne l’empruntent pas. Ils ne croyaient pas"),
    ("117. Je ne leur ai rien dit", "Je ne leur ai rien dit"),
    (
        'Ne dites pas: " Favorise- nous (Râ\'inâ) mais dites: " Regarde-nous (Unzurnâ)"; et écoutez!',
        "Ne dites pas : « Favorise- nous (Râ’inâ) mais dites : « Regarde-nous (Unzurnâ) » ; et écoutez !",
    ),
    (
        "Lorsque Ton Seigneur confia aux Anges: “Je vais établir”",
        "Lorsque Ton Seigneur confia aux Anges : « Je vais établir »",
    ),
    ("Ils disent : « Seigneur ! Ne détourne pas", "Ils disent : « Seigneur ! Ne détourne pas"),
    ('de dire : "Adorez Allah, mon Seigneur" Tant que', "de dire : « Adorez Allah, mon Seigneur » Tant que"),
    (
        'lorsqu’il leur fut dit : « Habitez cette cité, mais dites : "Rémission !" Entrez »',
        "lorsqu’il leur fut dit : « Habitez cette cité, mais dites : “Rémission !” Entrez »",
    ),
    ("Croirons-nous comme ont cru les faibles d’esprit?", "Croirons-nous comme ont cru les faibles d’esprit ?"),
    ("voir le verset 2:255 ; puis", "voir le verset 2:255 ; puis"),
    ("Qui donc ?!", "Qui donc ?!"),
    ("et qui confirme  ce qui était", "et qui confirme ce qui était"),
    ("à savoir:\n- Allâhu", "à savoir :\n- Allâhu"),
    ("(cette grâce)", "(cette grâce)"),
    (None, None),
]

APOSTROPHE_CASES = [
    ("crainte d'Allah", "crainte d’Allah"),
    ("crainte d’Allah", "crainte d’Allah"),
    ("Saba'", "Saba’"),
    (None, None),
]


@pytest.mark.parametrize(("text", "expected"), CLEAN_CASES)
def test_clean(text, expected):
    assert clean(text) == expected


@pytest.mark.parametrize(("text", "expected"), APOSTROPHE_CASES)
def test_apostrophes(text, expected):
    assert apostrophes(text) == expected


def test_clean_is_idempotent():
    for text, _ in CLEAN_CASES:
        once = clean(text)
        assert clean(once) == once
