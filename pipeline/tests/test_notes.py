"""Tests of the separation between tips for the user and internal working remarks (pipeline/notes.py)."""

import pytest

from notes import is_internal, split_note

SPLIT_CASES = [
    # (note, tip kept for the app, internal remarks removed)
    ("Pluriel : قلوب.", "Pluriel : قلوب.", None),
    ("Pluriel : قلوب. Le lemme du corpus est tronqué.", "Pluriel : قلوب.", "Le lemme du corpus est tronqué."),
    ("Se dit du cœur (Hamidullah, Maach). Pluriel : قلوب.", "Se dit du cœur. Pluriel : قلوب.", "Hamidullah … Maach"),
    (
        "Le corpus regroupe deux mots : « voir » et « savoir ».",
        "On regroupe ici deux mots : « voir » et « savoir ».",
        None,
    ),
    ("Mot très courant ; QUL-fr traduit « chose ».", "Mot très courant.", "QUL-fr traduit « chose »."),
    ("Désigne la prière, compté à part : la forme rituelle.", "Désigne la prière : la forme rituelle.", None),
    ("cf. 2:255. Kazimirski donne « trône ».", "Cf. 2:255.", "Kazimirski donne « trône »."),
    (
        "Ex. « kitâb » (livre). À noter : même racine que « écrire ».",
        "Ex. « kitâb » (livre). À noter : même racine que « écrire ».",
        None,
    ),
    ("QUL traduit mal ce mot.", None, "QUL traduit mal ce mot."),
    (None, None, None),
    ("   ", None, None),
]


@pytest.mark.parametrize(("note", "tip", "removed"), SPLIT_CASES)
def test_split_note(note, tip, removed):
    assert split_note(note) == (tip, removed)


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        ("Graphie du corpus pour ce mot", True),
        ("à vérifier", True),
        ("Le sens est trop vague", True),
        ("Sens confirmé par Hamidullah", True),
        ("Pluriel : قلوب", False),
        ("Même racine que « écrire ».", False),
        (None, False),
        ("", False),
    ],
)
def test_is_internal(text, expected):
    assert is_internal(text) is expected


def test_split_note_keeps_clean_tips_unchanged():
    tip = "Même racine que « kataba » (écrire) ; pluriel : كتب."
    assert split_note(tip) == (tip, None)
