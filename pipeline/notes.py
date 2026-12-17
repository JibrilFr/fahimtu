"""Separates internal working notes from the tips meant for the user.

In the "note" field of each word (data/meanings/*.json), the reviewers wrote both tips for the user
(« Pluriel : قُلُوب ») and working remarks (« Le lemme du corpus est tronqué », « QUL-fr traduit… »,
« Kazimirski donne… »). Those remarks do not belong in the app: they talk about our sources and our method,
with jargon a beginner does not understand.

  python pipeline/notes.py split  -> moves the internal remarks to "note_interne"
                                     (files data/meanings/*.json), then rebuilds verified_meanings.json
  python pipeline/notes.py check  -> lists the notes that still contain jargon

build_database.py also uses `split_note` as a filter: nothing that looks like an internal note
goes into the app database, and a warning reports it.
"""

import json
import re
import sys

from common import DATA

# What gives a working remark away: our sources, our tools, our method, our to-dos (French text).
INTERNAL = re.compile(
    r"""
      \bQUL\b | \bQAC\b | \bTODO\b | \bFIXME\b | \|
    | \b[Cc]orpus\b | \b[Ll]emmes?\b | [ÉéEe]tiquet
    | \bglos(?:e|es|er|ent|é)\b
    | \bKazimirski\b | \bWiktionnaire\b | \bHamidullah\b | \bMaach\b | \bMontada\b | \bMukhtasar\b
    | \banglais\s*[«:(] | \bmot\ à\ mot\s+(?:français|anglais|QUL)
    | \b[àÀ]\ (?:séparer|vérifier|corriger|revoir|écarter)\b
    | \b[Ll]es\ sources\ (?:divergent|concordent|hésitent)
    | \bcompté[es]?\ à\ part
    | \b[Pp]arts?\ calculées? | \b[Cc]atégorie\ corrigée | \b[Ss]ens\ confirmés?\ par | \bn'est\ pas\ retenu
    | \best\ (?:trop\ (?:faible|fort|général|large|vague|littéral|étroit|restreint)|imprécis|approximati\w*
                |une\ paraphrase|une\ périphrase|fautif|erroné\w*|un\ contresens)\b
""",
    re.X,
)

# A few working phrasings that still introduce a real tip: they are reworded instead of removed.
REWORDINGS = [
    (re.compile(r"\b(?:Le corpus|Ce lemme|Lemme qui) (?:réunit|regroupe)(?= deux\b)"), "On regroupe ici"),
    (re.compile(r"\bLe corpus range aussi ici\b"), "On range aussi ici"),
    (re.compile(r"\bGraphie du corpus pour\b"), "Autre graphie de"),
    (re.compile(r",? au présent dans le corpus\b"), ", au présent"),
    (re.compile(r", compté[es]? à part(?= :)"), ""),
    (re.compile(r", compté[es]? à part\b"), ""),
]

# Abbreviations after which a period does not end the sentence.
ABBREVIATIONS = ("cf.", "litt.", "env.", "ex.", "p.", "c.-à-d.", "J.-C.", "av.", "apr.", "etc.")

OPENERS, CLOSERS = "«(", "»)"


def is_internal(text):
    """True if the text contains a working-remark marker."""
    return bool(text and INTERNAL.search(text))


def _split_outside(text, separator):
    """Splits [text] at each [separator] located outside « » quotes and parentheses."""
    parts, depth, start, i = [], 0, 0, 0
    while i < len(text):
        c = text[i]
        if c in OPENERS:
            depth += 1
        elif c in CLOSERS:
            depth = max(0, depth - 1)
        elif depth == 0 and text.startswith(separator, i):
            parts.append(text[start:i])
            i += len(separator)
            start = i
            continue
        i += 1
    parts.append(text[start:])
    return parts


def _sentences(text):
    """Splits a note into sentences (outside quotes and parentheses, never after « cf. », « litt. »…)."""
    sentences, depth, start = [], 0, 0
    for i, c in enumerate(text):
        if c in OPENERS:
            depth += 1
        elif c in CLOSERS:
            depth = max(0, depth - 1)
        elif depth == 0 and c in ".!?…" and i + 1 < len(text) and text[i + 1] == " ":
            word = text[: i + 1].rsplit(" ", 1)[-1]
            if word in ABBREVIATIONS:
                continue
            following = text[i + 2 : i + 3]
            if following and (
                following.isupper() or following in "«(" or "؀" <= following <= "ۿ" or following.isdigit()
            ):
                sentences.append(text[start : i + 1])
                start = i + 2
    sentences.append(text[start:])
    return [p.strip() for p in sentences if p.strip()]


def _clean_parentheses(text, removed):
    """Removes, inside each parenthesis, the parts that are internal remarks (« (Hamidullah) »)."""
    res, i = [], 0
    while i < len(text):
        if text[i] != "(":
            res.append(text[i])
            i += 1
            continue
        # top-level parenthesis: find where it ends
        depth, j = 0, i
        while j < len(text):
            if text[j] == "(":
                depth += 1
            elif text[j] == ")":
                depth -= 1
                if depth == 0:
                    break
            j += 1
        inside = text[i + 1 : j]
        if not is_internal(inside):
            res.append(text[i : j + 1])
        else:
            kept = []
            for group in _split_outside(inside, " ; "):
                parts = list(_split_outside(group, ", "))
                good = [p for p in parts if not is_internal(p)]
                removed += [p.strip() for p in parts if is_internal(p)]
                if good:
                    kept.append(", ".join(good))
            if kept:
                res.append("(" + " ; ".join(kept) + ")")
            else:
                while res and res[-1] == " ":
                    res.pop()
        i = j + 1
    return "".join(res)


def _clause(text, removed):
    """A clause (between two « ; »): kept, cut before the offending comma, or removed."""
    if not is_internal(text):
        return text
    parts = _split_outside(text, ", ")
    kept = []
    for p in parts:
        if is_internal(p):
            break
        kept.append(p)
    start = ", ".join(kept).strip()
    if len(start) >= 12 and not start.endswith(":"):
        removed.append(", ".join(parts[len(kept) :]).strip())
        return start
    removed.append(text.strip())
    return None


def split_note(note):
    """(tip for the user or None, removed internal remarks or None)."""
    if not note or not note.strip():
        return None, None
    removed, sentences = [], []
    note_text = note.strip()
    for pattern, replacement in REWORDINGS:
        note_text = pattern.sub(replacement, note_text)
    for sentence in _sentences(note_text):
        end = sentence[-1] if sentence[-1] in ".!?…" else ""
        body = _clean_parentheses(sentence, removed)
        clauses = [p for p in (_clause(x, removed) for x in _split_outside(body, " ; ")) if p and p.strip()]
        if not clauses:
            continue
        text = " ; ".join(p.strip() for p in clauses).rstrip(" ,;:")
        if end and not text.endswith(end) and text[-1] not in ".!?…":
            text += end
        if text[0].islower() and text[0].isalpha():
            text = text[0].upper() + text[1:]
        sentences.append(text)
    clean = " ".join(sentences).strip() or None
    removed = [r.rstrip(" ,;") for r in removed if r.strip(" ,;.")]
    return clean, (" … ".join(removed) or None)


# ---------------------------------------------------------------- data files
def _json_format(text):
    """The indentation of a JSON file, to write it back identically."""
    d = json.loads(text)
    for indent in (2, 1, 4, 3):
        for end in ("", "\n"):
            if json.dumps(d, ensure_ascii=False, indent=indent) + end == text:
                return indent, end
    return 2, "\n"


def split_files():
    total, moved, emptied, reworded = 0, 0, 0, 0
    for p in sorted((DATA / "meanings").glob("*.json")):
        raw = p.read_bytes().decode("utf-8")
        crlf = "\r\n" in raw  # keep the file's line endings
        text = raw.replace("\r\n", "\n")
        indent, end = _json_format(text)
        d = json.loads(text)
        changed = False
        for e in d.get("mots", []):
            if not e.get("note"):
                continue
            total += 1
            clean, removed = split_note(e["note"])
            if removed is None:
                if clean != e["note"]:  # only reworded
                    e["note"] = clean
                    reworded += 1
                    changed = True
                continue
            moved += 1
            if clean is None:
                emptied += 1
            # Keep what was already set aside.
            before = e.get("note_interne")
            new = {}
            for k, v in e.items():
                new[k] = v
                if k == "note":
                    new["note"] = clean
                    new["note_interne"] = f"{before} … {removed}" if before else removed
            e.clear()
            e.update(new)
            changed = True
        if changed:
            output = json.dumps(d, ensure_ascii=False, indent=indent) + end
            p.write_bytes((output.replace("\n", "\r\n") if crlf else output).encode("utf-8"))
    print(
        f"{total} notes lues : {moved} contenaient des remarques internes, rangées dans « note_interne » "
        f"(dont {emptied} entièrement internes, retirées de l'appli) ; {reworded} autres seulement reformulées."
    )


def check():
    d = json.loads((DATA / "verified_meanings.json").read_text(encoding="utf-8"))
    n = 0
    for e in d["mots"].values():
        if is_internal(e.get("note")):
            n += 1
            print(f"- {e['lemme']} : {e['note']}")
    print(f"{n} note(s) avec du jargon interne.")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "split":
        split_files()
        import verification

        verification.merge()
    else:
        check()
