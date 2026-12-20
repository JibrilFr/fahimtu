"""Does a word of the Quran sound like the base word shown on the card, apart from its last vowel?

The Quran text (Uthmani spelling) and the base words (ordinary spelling) are not written the same way: long vowels,
hamza, marks of the recitation. `form_key` brings both to the same spelling and drops the ending, which changes with
the role of the word in the sentence (« rabbi », « rabbou »: the same word « rabb »)."""

import re
import unicodedata

FATHATAN, DAMMATAN, KASRATAN = "\u064b", "\u064c", "\u064d"
FATHA, DAMMA, KASRA, SHADDA, SUKUN = "\u064e", "\u064f", "\u0650", "\u0651", "\u0652"
MADDAH, DAGGER_ALIF = "\u0653", "\u0670"
VOWELS = FATHA + DAMMA + KASRA
ENDINGS = FATHATAN + DAMMATAN + KASRATAN + FATHA + DAMMA + KASRA + SHADDA


def form_key(text):
    # NFD puts the marks of a letter in a fixed order: vowel, shadda, then maddah and hamza.
    t = unicodedata.normalize("NFD", text)
    # The small waw and yaa of the Quran text are long vowels, the other small signs are marks of the recitation.
    t = t.replace("\u06e5", "و").replace("\u06e6", "ي")
    # A hamza written over a joining line stands on its own, whatever the letter before it.
    t = re.sub(f"\u0640([{ENDINGS}]*)[\u0654\u0655]", r"ء\1", t)
    t = re.sub(f"ى(?={SUKUN})", "ي", t)
    t = re.sub(f"[\u0640{SUKUN}\u06d6-\u06e4\u06e7-\u06ed]", "", t)
    t = t.replace("ٱ", "ا")
    # Waw and alif maqsura that only carry a dagger alif: the vowel is « â ».
    t = re.sub(f"[وى]{DAGGER_ALIF}", "ا", t).replace(DAGGER_ALIF, "ا")
    # The same letter is a yaa after « i » or when it carries a vowel or a shadda itself.
    t = re.sub(f"(?<={KASRA})ى|ى(?=[{VOWELS}{KASRATAN}{DAMMATAN}{SHADDA}])", "ي", t).replace("ى", "ا")
    # « آ » at the start is a hamza and a long vowel; elsewhere the maddah only stretches the vowel.
    t = re.sub(f"^ا{MADDAH}", "ءا", t).replace(MADDAH, "")
    t = re.sub(f"[اوي]([{ENDINGS}]*)[\u0654\u0655]", r"ء\1", t)
    t = re.sub("[\u0654\u0655]", "ء", t)
    for vowel, letter in ((FATHA, "ا"), (KASRA, "ي"), (DAMMA, "و")):
        t = re.sub(f"{vowel}({SHADDA}?)(?={letter}(?![{VOWELS}{SHADDA}]))", r"\1", t)
    # The first letter is doubled when it merges with the end of the previous word.
    t = re.sub(f"^(.)([{VOWELS}]?){SHADDA}", r"\1\2", t)
    t = re.sub(f"{FATHATAN}ا$|ا{FATHATAN}$", "", t)
    t = t.rstrip(ENDINGS)
    return re.sub("اا+", "ا", t)


def same_form(quran_form, base_word):
    """True if only the spelling or the ending differ."""
    return form_key(quran_form) == form_key(base_word)
