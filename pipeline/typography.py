"""French typography of the translations, applied while building the database.

The QuranEnc translations are kept word for word; only their typography is harmonized, because each
translator (and each digitization) has its own habits: « disent: "Nous croyons" », « un jour . »…

Rules (never touching the words):
- straight or English quotes (" “ ”) -> French quotes « », with a no-break space inside;
  in a text that already has « », the English quotes stay for quotes within the quote;
- no-break space before : ; ! ? (and none before . or ,);
- double spaces reduced to one;
- leading verse number (« 117. Je ne leur ai… ») removed: the app already shows the reference;
- straight apostrophe (') -> typographic apostrophe (’), as in most texts ([apostrophes]).

[apostrophes] also applies, on its own, to the other French texts of the database (meanings, notes,
explanations…): see build_database.py. Never to phonetics or transliterated names, where the apostrophe is a
technical value.

Quotes opened in one verse and closed in another stay as they are here (when reading the Quran, the verses
follow each other). The app pairs them when it shows a single verse (example verses).

Tests: pipeline/tests/test_typography.py (python -m pytest).
"""

import re

NBSP = " "
_SPACES = "[ \t  ]"
_QUOTES = '"“”«»'


def _quote_kind(text, i, open_count):
    """Returns "opening" or "closing" for the quote at position i, based on what surrounds it."""
    c = text[i]
    if c in "«“":
        return "opening"
    if c in "»”":
        return "closing"
    before = text[i - 1] if i > 0 else " "
    after = text[i + 1] if i + 1 < len(text) else " "
    space_before = before.isspace() or before in "([—–-"
    space_after = after.isspace() or after in ".,;:!?)]"
    if space_before and not space_after:
        return "opening"
    if space_after and not space_before:
        return "closing"
    # Surrounded by spaces (« dites: " Regarde-nous ») or attached on both sides: after a colon, a quote
    # starts; otherwise alternate.
    if text[:i].rstrip().endswith(":"):
        return "opening"
    return "closing" if open_count > 0 else "opening"


def _quotes(text):
    french = "«" in text or "»" in text
    res = []
    open_count = 0
    i = 0
    while i < len(text):
        c = text[i]
        if c not in _QUOTES or (french and c in "“”"):
            res.append(c)
            i += 1
            continue
        kind = _quote_kind(text, i, open_count)
        inner = french and c == '"'  # quote within a quote: English quotes
        if kind == "opening":
            open_count += 1
            res.append("“" if inner else "«" + NBSP)
            i += 1
            while i < len(text) and text[i] in "   ":
                i += 1
        else:
            open_count = max(0, open_count - 1)
            while res and res[-1] in (" ", NBSP, " "):
                res.pop()
            res.append("”" if inner else NBSP + "»")
            i += 1
    return "".join(res)


def apostrophes(text):
    """Straight apostrophes (') -> typographic (’), « d''humiliation » (doubled by mistake) -> « d’humiliation ».
    Transliterations (« 'Âd », « Saba' ») also get ’: that is the translations' usage. None stays None."""
    if not text:
        return text
    t = re.sub(r"(?<=\w)''(?=\w)", "’", text)
    return t.replace("'", "’")


def clean(text):
    """The translation with clean French typography. None stays None."""
    if not text:
        return text
    t = apostrophes(text)
    # Leading verse number (Montada): « 117. Je ne… »
    t = re.sub(r"^\d+\.\s+", "", t)
    t = _quotes(t)
    # No space before a period or a comma; « pas .Ils » -> « pas. Ils ».
    t = re.sub(_SPACES + r"+\.(?=[^\W\d_])", ". ", t)
    t = re.sub(_SPACES + r"+([.,])", r"\1", t)
    # No-break space before : ; ! ? (not between two marks « ?! », nor after « « », nor in « 2:255 »).
    t = re.sub(r"(?<=[^\s:;!?«(\[\d])" + _SPACES + r"*([:;!?])", NBSP + r"\1", t)
    t = re.sub(r"(?<=\d)" + _SPACES + r"+([;!?])", NBSP + r"\1", t)
    t = re.sub(r"(?<=\d)" + _SPACES + r"*:(?!\d)", NBSP + ":", t)
    # A space after : ; ! ? when a letter follows directly (« dit:Je » -> « dit : Je »).
    t = re.sub(r"([;!?])(?=[^\W\d_])", r"\1 ", t)
    t = re.sub(r"(?<!\d):(?=[^\W\d_])", ": ", t)
    # No space just inside parentheses and brackets: « ( As-Ṣalāt ) » -> « (As-Ṣalāt) ».
    t = re.sub(r"([(\[])" + _SPACES + r"+", r"\1", t)
    t = re.sub(_SPACES + r"+([)\]])", r"\1", t)
    # Double spaces (line breaks stay).
    t = re.sub(r"[ \t]{2,}", " ", t)
    t = re.sub(r" ?  ?", NBSP, t)
    t = "\n".join(line.strip() for line in t.split("\n"))
    return t
