"""Typographie française des traductions, appliquée en construisant la base.

Les traductions de QuranEnc sont reprises mot pour mot ; seule leur typographie est harmonisée, parce que
chaque traducteur (et chaque numérisation) a ses habitudes : « disent: "Nous croyons" », « un jour . »…

Règles (sans jamais toucher aux mots) :
- guillemets droits ou anglais (" “ ”) → guillemets français « », avec une espace insécable à l'intérieur ;
  dans un texte qui a déjà des « », les guillemets anglais restent pour les citations dans la citation ;
- espace insécable avant : ; ! ? (et aucune avant . ou ,) ;
- espaces en double réduites à une ;
- numéro de verset en tête (« 117. Je ne leur ai… ») retiré : l'appli affiche déjà la référence ;
- apostrophe droite (') → apostrophe typographique (’), comme dans la plupart des textes ([apostrophes]).

[apostrophes] s'applique aussi, seule, aux autres textes français de la base (sens, notes, explications…) :
voir construire.py. Jamais aux phonétiques ni aux noms translittérés, où l'apostrophe est une valeur technique.

Les guillemets ouverts dans un verset et fermés dans un autre restent tels quels ici (dans la lecture du Coran,
les versets se suivent). L'appli les apparie quand elle montre un verset seul (versets d'exemple).

Usage : python pipeline/typographie.py   (lance les tests)
"""
import re

INSECABLE = " "
_ESPACES = "[ \t  ]"
_GUILLEMETS = '"“”«»'


def _sorte_guillemet(texte, i, ouverts):
    """« ouvrant » ou « fermant » pour le guillemet en position i, d'après ce qui l'entoure."""
    c = texte[i]
    if c in "«“":
        return "ouvrant"
    if c in "»”":
        return "fermant"
    avant = texte[i - 1] if i > 0 else " "
    apres = texte[i + 1] if i + 1 < len(texte) else " "
    espace_avant = avant.isspace() or avant in "([—–-"
    espace_apres = apres.isspace() or apres in ".,;:!?)]"
    if espace_avant and not espace_apres:
        return "ouvrant"
    if espace_apres and not espace_avant:
        return "fermant"
    # Entouré d'espaces (« dites: " Regarde-nous ») ou collé des deux côtés : après deux-points, une citation
    # commence ; sinon on alterne.
    if texte[:i].rstrip().endswith(":"):
        return "ouvrant"
    return "fermant" if ouverts > 0 else "ouvrant"


def _guillemets(texte):
    francais = "«" in texte or "»" in texte
    res = []
    ouverts = 0
    i = 0
    while i < len(texte):
        c = texte[i]
        if c not in _GUILLEMETS or (francais and c in "“”"):
            res.append(c)
            i += 1
            continue
        sorte = _sorte_guillemet(texte, i, ouverts)
        interieur = francais and c == '"'  # citation dans une citation : guillemets anglais
        if sorte == "ouvrant":
            ouverts += 1
            res.append("“" if interieur else "«" + INSECABLE)
            i += 1
            while i < len(texte) and texte[i] in "   ":
                i += 1
        else:
            ouverts = max(0, ouverts - 1)
            while res and res[-1] in (" ", INSECABLE, " "):
                res.pop()
            res.append("”" if interieur else INSECABLE + "»")
            i += 1
    return "".join(res)


def apostrophes(texte):
    """Apostrophes droites (') → typographiques (’), « d''humiliation » (doublée par erreur) → « d’humiliation ».
    Les translittérations (« 'Âd », « Saba' ») prennent aussi ’ : c'est l'usage des traductions. None reste None."""
    if not texte:
        return texte
    t = re.sub(r"(?<=\w)''(?=\w)", "’", texte)
    return t.replace("'", "’")


def nettoyer(texte):
    """La traduction avec une typographie française propre. None reste None."""
    if not texte:
        return texte
    t = apostrophes(texte)
    # Numéro de verset en tête (Montada) : « 117. Je ne… »
    t = re.sub(r"^\d+\.\s+", "", t)
    t = _guillemets(t)
    # Pas d'espace avant le point ni la virgule ; « pas .Ils » → « pas. Ils ».
    t = re.sub(_ESPACES + r"+\.(?=[^\W\d_])", ". ", t)
    t = re.sub(_ESPACES + r"+([.,])", r"\1", t)
    # Espace insécable avant : ; ! ? (pas entre deux signes « ?! », ni après « « », ni dans « 2:255 »).
    t = re.sub(r"(?<=[^\s:;!?«(\[\d])" + _ESPACES + r"*([:;!?])", INSECABLE + r"\1", t)
    t = re.sub(r"(?<=\d)" + _ESPACES + r"+([;!?])", INSECABLE + r"\1", t)
    t = re.sub(r"(?<=\d)" + _ESPACES + r"*:(?!\d)", INSECABLE + ":", t)
    # Une espace après : ; ! ? quand une lettre suit directement (« dit:Je » → « dit : Je »).
    t = re.sub(r"([;!?])(?=[^\W\d_])", r"\1 ", t)
    t = re.sub(r"(?<!\d):(?=[^\W\d_])", ": ", t)
    # Pas d'espace juste à l'intérieur des parenthèses et crochets : « ( As-Ṣalāt ) » → « (As-Ṣalāt) ».
    t = re.sub(r"([(\[])" + _ESPACES + r"+", r"\1", t)
    t = re.sub(_ESPACES + r"+([)\]])", r"\1", t)
    # Espaces en double (les retours à la ligne restent).
    t = re.sub(r"[ \t]{2,}", " ", t)
    t = re.sub(r" ?  ?", INSECABLE, t)
    t = "\n".join(ligne.strip() for ligne in t.split("\n"))
    return t


TESTS = [
    ("accomplissent la prière ( As-Ṣalāt ) et qui", "accomplissent la prière (As-Ṣalāt) et qui"),
    ('Et parmi les gens, il y a ceux qui disent: "Nous croyons en Allah et au Jour Dernier!" tandis qu’en fait',
     "Et parmi les gens, il y a ceux qui disent : « Nous croyons en Allah et au Jour Dernier ! » tandis qu’en fait"),
    ("acquittez l'aumône (Az- Zakāt) , et inclinez-vous", "acquittez l’aumône (Az- Zakāt), et inclinez-vous"),
    ("en état d''humiliation ! Voilà les 'Âd", "en état d’humiliation\u00a0! Voilà les ’Âd"),
    ("C’est un devoir pour les pieux .", "C’est un devoir pour les pieux."),
    ("qu’ils ne l’empruntent pas .Ils ne croyaient pas", "qu’ils ne l’empruntent pas. Ils ne croyaient pas"),
    ("117. Je ne leur ai rien dit", "Je ne leur ai rien dit"),
    ('Ne dites pas: " Favorise- nous (Râ\'inâ) mais dites: " Regarde-nous (Unzurnâ)"; et écoutez!',
     "Ne dites pas : « Favorise- nous (Râ’inâ) mais dites : « Regarde-nous (Unzurnâ) » ; et écoutez !"),
    ("Lorsque Ton Seigneur confia aux Anges: “Je vais établir”",
     "Lorsque Ton Seigneur confia aux Anges : « Je vais établir »"),
    ("Ils disent : « Seigneur ! Ne détourne pas", "Ils disent : « Seigneur ! Ne détourne pas"),
    ('de dire : "Adorez Allah, mon Seigneur" Tant que', 'de dire : « Adorez Allah, mon Seigneur » Tant que'),
    ('lorsqu’il leur fut dit : « Habitez cette cité, mais dites : "Rémission !" Entrez »',
     "lorsqu’il leur fut dit : « Habitez cette cité, mais dites : “Rémission !” Entrez »"),
    ("Croirons-nous comme ont cru les faibles d’esprit?", "Croirons-nous comme ont cru les faibles d’esprit ?"),
    ("voir le verset 2:255 ; puis", "voir le verset 2:255 ; puis"),
    ("Qui donc ?!", "Qui donc ?!"),
    ("et qui confirme  ce qui était", "et qui confirme ce qui était"),
    ("à savoir:\n- Allâhu", "à savoir :\n- Allâhu"),
    ("(cette grâce)", "(cette grâce)"),
    (None, None),
]

TESTS_APOSTROPHES = [
    ("crainte d'Allah", "crainte d’Allah"),
    ("crainte d’Allah", "crainte d’Allah"),
    ("Saba'", "Saba’"),
    (None, None),
]


if __name__ == "__main__":
    import sys
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    echecs = 0
    for entree, attendu in TESTS:
        r = nettoyer(entree)
        if r != attendu:
            echecs += 1
            print(f"ÉCHEC\n  entrée  : {entree!r}\n  obtenu  : {r!r}\n  attendu : {attendu!r}")
    for entree, attendu in TESTS_APOSTROPHES:
        r = apostrophes(entree)
        if r != attendu:
            echecs += 1
            print(f"ÉCHEC (apostrophes)\n  entrée  : {entree!r}\n  obtenu  : {r!r}\n  attendu : {attendu!r}")
    total = len(TESTS) + len(TESTS_APOSTROPHES)
    print(f"{total - echecs}/{total} tests réussis")
    sys.exit(1 if echecs else 0)
