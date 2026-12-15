"""Prépare les dossiers de vérification des sens (un par lot de mots), et fusionne
les résultats.

  python pipeline/verification.py preparer 443 10   -> build/verification/lot_01.json …
  python pipeline/verification.py fusionner         -> donnees/sens_verifies.json

Chaque dossier rassemble, pour chaque mot : ses sens mot à mot (QUL français et
anglais, regroupés et comptés), deux versets d'exemple avec deux traductions
françaises, ses formes, sa racine (sens du Wiktionnaire, page de Kazimirski) et
la famille de la racine. Le vérificateur croise ces sources et écrit le sens
retenu dans donnees/sens/lot_XX.json.
"""
import collections
import json
import sys

from commun import BUILD, DONNEES, charger_morphologie, charger_qul, charger_quranenc, charger_tanzil, ecrire_json, lire_json
import lexique
import phonetique
import racines as rac


def preparer(n_mots, n_lots):
    mots = charger_morphologie()
    qfr, qen = charger_qul("french"), charger_qul("english")
    classes = lexique.construire(mots, qfr, qen)
    tanzil = charger_tanzil()
    hamid = charger_quranenc("french_hameedullah")
    maach = charger_quranenc("french_rashid")
    kaz = rac.Kazimirski()
    wik = rac.charger_wiktionnaire()

    famille = collections.defaultdict(list)
    for d in classes:
        if d["racine"]:
            famille[d["racine"]].append(d)

    def exemple(ref):
        s, a, w = ref
        return {
            "ref": f"{s}:{a}", "mot_n": w, "mot_arabe": mots[ref].forme,
            "verset_arabe": tanzil[(s, a)],
            "hamidullah": hamid[(s, a)]["translation"], "maach": maach[(s, a)]["translation"],
            "qul_fr_du_mot": qfr.get(ref, ""), "qul_en_du_mot": qen.get(ref, ""),
        }

    choisis = classes[:n_mots]
    racine_deja = set()
    lots = [[] for _ in range(n_lots)]
    racines_lots = [[] for _ in range(n_lots)]
    for i, d in enumerate(choisis):
        lot = i % n_lots  # répartition en peigne : chaque lot a des mots fréquents et rares
        en = d["gloses_en"].most_common(8)
        fr = d["gloses_fr"].most_common(8)
        refs_ex = [d["ex_en"][en[0][0]]]
        if len(en) > 1 and en[1][1] >= 3:
            refs_ex.append(d["ex_en"][en[1][0]])
        entree = {
            "rang": d["rang"], "lemme": d["lemme"], "racine": lexique.racine_lettres(d["racine"]),
            "categorie_proposee": d["categorie"], "nature_corpus": dict(d["pos"]),
            "occurrences": d["occurrences"],
            "phonetique": phonetique.transcrire(d["lemme"], "fr"),
            "gloses_anglaises_qul": [[g, c] for g, c in en],
            "gloses_francaises_qul": [[g, c] for g, c in fr],
            "formes": [[f, desc, c] for (f, desc), c in d["formes"].most_common(5)],
            "exemples": [exemple(r) for r in refs_ex],
        }
        lots[lot].append(entree)
        r = d["racine"]
        if r and r not in racine_deja:
            racine_deja.add(r)
            w = wik.get(rac._cle_almanac(r))
            tome, page = kaz.reference(r)
            racines_lots[lot].append({
                "racine": lexique.racine_lettres(r),
                "wiktionnaire": w["sens"] if w else None,
                "kazimirski": f"tome {tome}, page {page}",
                "commande_kazimirski": f"python pipeline/racines.py {r}",
                "famille": [[f["lemme"], f["occurrences"], f["gloses_en"].most_common(1)[0][0]]
                            for f in famille[r][:10]],
            })
    for i in range(n_lots):
        ecrire_json(BUILD / "verification" / f"lot_{i + 1:02d}.json",
                    {"mots": lots[i], "racines": racines_lots[i]})
        print(f"lot_{i + 1:02d} : {len(lots[i])} mots, {len(racines_lots[i])} racines")


def fusionner():
    sens, racines_res, problemes = {}, {}, []
    for p in sorted((DONNEES / "sens").glob("lot_*.json")):
        d = lire_json(p, {})
        for e in d.get("mots", []):
            if e.get("lemme") in sens:
                problemes.append(f"doublon {e['lemme']} ({p.name})")
            sens[e["lemme"]] = e
        for r in d.get("racines", []):
            racines_res[r["racine"]] = r
    ecrire_json(DONNEES / "sens_verifies.json",
                {"_explication": "Sens vérifiés (méthode : cahier des charges, §13). Produit par pipeline/verification.py à partir de donnees/sens/.",
                 "mots": sens, "racines": racines_res})
    print(f"{len(sens)} mots, {len(racines_res)} racines ; problèmes : {problemes or 'aucun'}")


if __name__ == "__main__":
    if sys.argv[1] == "preparer":
        preparer(int(sys.argv[2]), int(sys.argv[3]))
    else:
        fusionner()
