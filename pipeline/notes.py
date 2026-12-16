"""Sépare les notes de travail internes des astuces destinées à l'utilisateur.

Les vérificateurs ont écrit, dans le champ « note » de chaque mot (donnees/sens/*.json), à la fois
des astuces pour l'utilisateur (« Pluriel : قُلُوب ») et des remarques de travail (« Le lemme du corpus
est tronqué », « QUL-fr traduit… », « Kazimirski donne… »). Ces remarques n'ont rien à faire dans l'appli :
elles parlent de nos sources et de notre méthode, avec un jargon qu'un débutant ne comprend pas.

  python pipeline/notes.py separer   -> range les remarques internes dans « note_interne »
                                        (fichiers donnees/sens/*.json), puis refait sens_verifies.json
  python pipeline/notes.py controler -> liste les notes qui contiennent encore du jargon

construire.py utilise aussi `separer` comme filtre : rien de ce qui ressemble à une note interne
n'entre dans la base de l'appli, et un avertissement le signale.
"""
import json
import re
import sys

from commun import DONNEES

# Ce qui trahit une remarque de travail : nos sources, nos outils, notre méthode, nos « à faire ».
INTERNE = re.compile(r"""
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
""", re.X)

# Quelques tournures de travail qui annoncent pourtant une vraie astuce : on les reformule au lieu de tout retirer.
REFORMULATIONS = [
    (re.compile(r"\b(?:Le corpus|Ce lemme|Lemme qui) (?:réunit|regroupe)(?= deux\b)"), "On regroupe ici"),
    (re.compile(r"\bLe corpus range aussi ici\b"), "On range aussi ici"),
    (re.compile(r"\bGraphie du corpus pour\b"), "Autre graphie de"),
    (re.compile(r",? au présent dans le corpus\b"), ", au présent"),
    (re.compile(r", compté[es]? à part(?= :)"), ""),
    (re.compile(r", compté[es]? à part\b"), ""),
]

# Abréviations après lesquelles un point ne termine pas la phrase.
ABREVIATIONS = ("cf.", "litt.", "env.", "ex.", "p.", "c.-à-d.", "J.-C.", "av.", "apr.", "etc.")

OUVRANTS, FERMANTS = "«(", "»)"


def interne(texte):
    """Vrai si le texte contient une marque de remarque de travail."""
    return bool(texte and INTERNE.search(texte))


def _decouper(texte, separateur):
    """Coupe [texte] à chaque [separateur] situé hors des guillemets « » et des parenthèses."""
    morceaux, profondeur, debut, i = [], 0, 0, 0
    while i < len(texte):
        c = texte[i]
        if c in OUVRANTS:
            profondeur += 1
        elif c in FERMANTS:
            profondeur = max(0, profondeur - 1)
        elif profondeur == 0 and texte.startswith(separateur, i):
            morceaux.append(texte[debut:i])
            i += len(separateur)
            debut = i
            continue
        i += 1
    morceaux.append(texte[debut:])
    return morceaux


def _phrases(texte):
    """Coupe une note en phrases (hors guillemets et parenthèses, sans couper après « cf. », « litt. »…)."""
    phrases, profondeur, debut = [], 0, 0
    for i, c in enumerate(texte):
        if c in OUVRANTS:
            profondeur += 1
        elif c in FERMANTS:
            profondeur = max(0, profondeur - 1)
        elif profondeur == 0 and c in ".!?…" and i + 1 < len(texte) and texte[i + 1] == " ":
            mot = texte[:i + 1].rsplit(" ", 1)[-1]
            if mot in ABREVIATIONS:
                continue
            suite = texte[i + 2:i + 3]
            if suite and (suite.isupper() or suite in "«(" or "؀" <= suite <= "ۿ" or suite.isdigit()):
                phrases.append(texte[debut:i + 1])
                debut = i + 2
    phrases.append(texte[debut:])
    return [p.strip() for p in phrases if p.strip()]


def _nettoyer_parentheses(texte, retires):
    """Retire, dans chaque parenthèse, les parties qui sont des remarques internes (« (Hamidullah) »)."""
    res, i = [], 0
    while i < len(texte):
        if texte[i] != "(":
            res.append(texte[i])
            i += 1
            continue
        # parenthèse de premier niveau : on cherche sa fin
        profondeur, j = 0, i
        while j < len(texte):
            if texte[j] == "(":
                profondeur += 1
            elif texte[j] == ")":
                profondeur -= 1
                if profondeur == 0:
                    break
            j += 1
        interieur = texte[i + 1:j]
        if not interne(interieur):
            res.append(texte[i:j + 1])
        else:
            gardes = []
            for groupe in _decouper(interieur, " ; "):
                parties = [p for p in _decouper(groupe, ", ")]
                bonnes = [p for p in parties if not interne(p)]
                retires += [p.strip() for p in parties if interne(p)]
                if bonnes:
                    gardes.append(", ".join(bonnes))
            if gardes:
                res.append("(" + " ; ".join(gardes) + ")")
            else:
                while res and res[-1] == " ":
                    res.pop()
        i = j + 1
    return "".join(res)


def _proposition(texte, retires):
    """Une proposition (entre deux « ; ») : gardée, raccourcie avant la virgule fautive, ou retirée."""
    if not interne(texte):
        return texte
    parties = _decouper(texte, ", ")
    gardees = []
    for p in parties:
        if interne(p):
            break
        gardees.append(p)
    debut = ", ".join(gardees).strip()
    if len(debut) >= 12 and not debut.endswith(":"):
        retires.append(", ".join(parties[len(gardees):]).strip())
        return debut
    retires.append(texte.strip())
    return None


def separer(note):
    """(astuce pour l'utilisateur ou None, remarques internes retirées ou None)."""
    if not note or not note.strip():
        return None, None
    retires, phrases = [], []
    texte_note = note.strip()
    for motif, remplacement in REFORMULATIONS:
        texte_note = motif.sub(remplacement, texte_note)
    for phrase in _phrases(texte_note):
        fin = phrase[-1] if phrase[-1] in ".!?…" else ""
        corps = _nettoyer_parentheses(phrase, retires)
        propositions = [p for p in (_proposition(x, retires) for x in _decouper(corps, " ; ")) if p and p.strip()]
        if not propositions:
            continue
        texte = " ; ".join(p.strip() for p in propositions).rstrip(" ,;:")
        if fin and not texte.endswith(fin) and texte[-1] not in ".!?…":
            texte += fin
        if texte[0].islower() and texte[0].isalpha():
            texte = texte[0].upper() + texte[1:]
        phrases.append(texte)
    propre = " ".join(phrases).strip() or None
    retires = [r.rstrip(" ,;") for r in retires if r.strip(" ,;.")]
    return propre, (" … ".join(retires) or None)


# ---------------------------------------------------------------- fichiers de données
def _format(texte):
    """L'indentation d'un fichier JSON, pour le réécrire à l'identique."""
    d = json.loads(texte)
    for indent in (2, 1, 4, 3):
        for fin in ("", "\n"):
            if json.dumps(d, ensure_ascii=False, indent=indent) + fin == texte:
                return indent, fin
    return 2, "\n"


def separer_fichiers():
    total, deplacees, vides, reformulees = 0, 0, 0, 0
    for p in sorted((DONNEES / "sens").glob("*.json")):
        brut = p.read_bytes().decode("utf-8")
        crlf = "\r\n" in brut  # on garde les fins de ligne du fichier
        texte = brut.replace("\r\n", "\n")
        indent, fin = _format(texte)
        d = json.loads(texte)
        change = False
        for e in d.get("mots", []):
            if not e.get("note"):
                continue
            total += 1
            propre, retire = separer(e["note"])
            if retire is None:
                if propre != e["note"]:  # seulement reformulée
                    e["note"] = propre
                    reformulees += 1
                    change = True
                continue
            deplacees += 1
            if propre is None:
                vides += 1
            # On garde ce qui était déjà rangé à part.
            avant = e.get("note_interne")
            nouveau = {}
            for k, v in e.items():
                nouveau[k] = v
                if k == "note":
                    nouveau["note"] = propre
                    nouveau["note_interne"] = f"{avant} … {retire}" if avant else retire
            e.clear()
            e.update(nouveau)
            change = True
        if change:
            sortie = json.dumps(d, ensure_ascii=False, indent=indent) + fin
            p.write_bytes((sortie.replace("\n", "\r\n") if crlf else sortie).encode("utf-8"))
    print(f"{total} notes lues : {deplacees} contenaient des remarques internes, rangées dans « note_interne » "
          f"(dont {vides} entièrement internes, retirées de l'appli) ; {reformulees} autres seulement reformulées.")


def controler():
    d = json.loads((DONNEES / "sens_verifies.json").read_text(encoding="utf-8"))
    n = 0
    for e in d["mots"].values():
        if interne(e.get("note")):
            n += 1
            print(f"- {e['lemme']} : {e['note']}")
    print(f"{n} note(s) avec du jargon interne.")


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "separer":
        separer_fichiers()
        import verification
        verification.fusionner()
    else:
        controler()
