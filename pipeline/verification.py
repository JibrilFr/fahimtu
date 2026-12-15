"""Prépare les dossiers de vérification des sens (un par lot de mots), et fusionne
les résultats.

  python pipeline/verification.py preparer 443 10   -> build/verification/lot_01.json …
  python pipeline/verification.py preparer_reste 55 90 10   -> lots des mots pas encore vérifiés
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


def forme_suspecte(d):
    """Vrai si la forme de base d'un verbe n'a pas l'allure d'un passé « il » (أَحْبَبْ, يَشْعُرُ, مَلَكَتْ…)."""
    if d["categorie"] != "verbe":
        return False
    a = d["lemme"].split("|")[0]
    fin_ok = a.endswith("َ") or a.endswith("ى") or a.endswith("ا")
    present = a[:2] in ("يَ", "يُ", "تُ", "نُ") or a.startswith("أُ")
    return (not fin_ok) or present or a.endswith("تْ") or a.endswith("ت")


def preparer_reste(taille_moyens, taille_rares, premier_numero, limite_palier=1956):
    """Lots pour tous les mots pas encore vérifiés :
    - mots jusqu'au palier 95 % (rang <= limite_palier) : lots de taille_moyens, dossier complet ;
    - mots plus rares : lots de taille_rares, dossier allégé (une traduction, tous les versets s'il y en a peu)."""
    mots = charger_morphologie()
    qfr, qen = charger_qul("french"), charger_qul("english")
    classes = lexique.construire(mots, qfr, qen)
    tanzil = charger_tanzil()
    hamid = charger_quranenc("french_hameedullah")
    maach = charger_quranenc("french_rashid")
    kaz = rac.Kazimirski()
    wik = rac.charger_wiktionnaire()
    verifies = lire_json(DONNEES / "sens_verifies.json", {"mots": {}, "racines": {}})
    deja_mots = set(verifies["mots"])
    deja_racines = set(verifies["racines"])

    famille = collections.defaultdict(list)
    for d in classes:
        if d["racine"]:
            famille[d["racine"]].append(d)

    def exemple(ref, complet):
        s, a, w = ref
        e = {"ref": f"{s}:{a}", "mot_n": w, "mot_arabe": mots[ref].forme, "verset_arabe": tanzil[(s, a)],
             "hamidullah": hamid[(s, a)]["translation"],
             "qul_fr_du_mot": qfr.get(ref, ""), "qul_en_du_mot": qen.get(ref, "")}
        if complet:
            e["maach"] = maach[(s, a)]["translation"]
        return e

    def entree(d, complet):
        en = d["gloses_en"].most_common(8 if complet else 5)
        fr = d["gloses_fr"].most_common(8 if complet else 5)
        if d["occurrences"] <= 3:
            refs_ex = d["refs"][:3]
        else:
            refs_ex = [d["ex_en"][en[0][0]]]
            if len(en) > 1 and (en[1][1] >= 3 or d["occurrences"] <= 8):
                refs_ex.append(d["ex_en"][en[1][0]])
        e = {
            "rang": d["rang"], "lemme": d["lemme"], "racine": lexique.racine_lettres(d["racine"]),
            "categorie_proposee": d["categorie"], "nature_corpus": dict(d["pos"]),
            "occurrences": d["occurrences"],
            "phonetique": phonetique.transcrire(d["lemme"].split("|")[0], "fr", d["categorie"] == "verbe"),
            "gloses_anglaises_qul": [[g, c] for g, c in en],
            "gloses_francaises_qul": [[g, c] for g, c in fr],
            "formes": [[f, desc, c] for (f, desc), c in d["formes"].most_common(5)],
            "exemples": [exemple(r, complet) for r in refs_ex],
        }
        if forme_suspecte(d):
            e["forme_de_base_a_verifier"] = True
        return e

    def racine_entree(r):
        w = wik.get(rac._cle_almanac(r))
        tome, page = kaz.reference(r)
        fam = []
        for f in famille[r][:10]:
            v = verifies["mots"].get(f["lemme"])
            fam.append([f["lemme"], f["occurrences"], v["sens"] if v else f["gloses_en"].most_common(1)[0][0]])
        return {"racine": lexique.racine_lettres(r), "wiktionnaire": w["sens"] if w else None,
                "kazimirski": f"tome {tome}, page {page}", "commande_kazimirski": f"python pipeline/racines.py {r}",
                "famille": fam}

    reste = [d for d in classes if d["lemme"] not in deja_mots]
    groupes = [([d for d in reste if d["rang"] <= limite_palier], taille_moyens, True),
               ([d for d in reste if d["rang"] > limite_palier], taille_rares, False)]
    numero = premier_numero
    racine_deja = set(deja_racines)
    for liste, taille, complet in groupes:
        n_lots = max(1, -(-len(liste) // taille))
        lots = [[] for _ in range(n_lots)]
        rlots = [[] for _ in range(n_lots)]
        for i, d in enumerate(liste):
            k = i % n_lots
            lots[k].append(entree(d, complet))
            r = d["racine"]
            lettres = lexique.racine_lettres(r)
            if r and lettres not in racine_deja:
                racine_deja.add(lettres)
                rlots[k].append(racine_entree(r))
        for k in range(n_lots):
            nom = f"lot_{numero:02d}"
            ecrire_json(BUILD / "verification" / f"{nom}.json", {"mots": lots[k], "racines": rlots[k]})
            numero += 1
        print(f"{'palier 95 %' if complet else 'mots rares'} : {len(liste)} mots en {n_lots} lots "
              f"(lot_{numero - n_lots:02d} à lot_{numero - 1:02d})")


THEMES = {"Allah et ses attributs", "Foi et culte", "Au-delà", "Univers et nature", "Animaux", "Corps humain",
          "Personnes et famille", "Temps", "Lieux et habitat", "Objets et nourriture", "Qualités et sentiments",
          "Parole et savoir"}
CATEGORIES = {"nom", "verbe", "mot outil", "nom propre"}
CONFIANCES = {"haute", "moyenne", "basse"}
METHODES = {"sources concordantes", "vérifié par recherche"}
ANGLAIS = {"the", "and", "of", "to", "with", "which", "who", "when", "not", "is", "are", "be", "they", "you"}


def controler(e, lot):
    """Liste des anomalies d'une entrée vérifiée."""
    pb = []
    s = e.get("sens") or ""
    if not s.strip():
        pb.append("sens vide")
    if len(s) > 45:
        pb.append(f"sens long ({len(s)} car.)")
    if set(s.lower().replace(",", " ").split()) & ANGLAIS:
        pb.append(f"mot anglais ? « {s} »")
    if e.get("categorie") not in CATEGORIES:
        pb.append(f"catégorie {e.get('categorie')!r}")
    if e.get("theme") not in THEMES and e.get("theme") is not None:
        pb.append(f"thème {e.get('theme')!r}")
    if e.get("confiance") not in CONFIANCES:
        pb.append(f"confiance {e.get('confiance')!r}")
    if e.get("methode") not in METHODES:
        pb.append(f"méthode {e.get('methode')!r}")
    for sc in e.get("sens_contexte") or []:
        if not sc.get("sens"):
            pb.append("sens_contexte sans sens")
    fb = e.get("forme_de_base")
    if fb and not any("\u0621" <= c <= "\u064A" for c in fb):
        pb.append(f"forme_de_base sans lettre arabe : {fb!r}")
    return [f"{lot} · {e.get('lemme')} : {x}" for x in pb]


def fusionner():
    sens, racines_res, problemes = {}, {}, []
    fichiers = sorted((DONNEES / "sens").glob("lot_*.json")) + [DONNEES / "sens" / "corrections.json"]
    for p in fichiers:
        if not p.exists():
            continue
        correction = p.name == "corrections.json"
        d = lire_json(p, {})
        entree = lire_json(BUILD / "verification" / p.name, {})
        attendus = [m["lemme"] for m in entree.get("mots", [])]
        recus = [m.get("lemme") for m in d.get("mots", [])]
        if attendus and attendus != recus:
            manquants = set(attendus) - set(recus)
            problemes.append(f"{p.name} : liste différente de l'entrée (manquants : {sorted(manquants)[:5]})")
        for e in d.get("mots", []):
            if e.get("lemme") in sens and not correction:
                problemes.append(f"doublon {e['lemme']} ({p.name})")
            problemes += controler(e, p.stem)
            sens[e["lemme"]] = e
        for r in d.get("racines", []):
            if not (r.get("sens") or "").strip():
                problemes.append(f"{p.stem} · racine {r.get('racine')} : sens vide")
            racines_res[r["racine"]] = r
    # règle d'harmonisation (validée) : pas de « déjà connu en français » sur les noms propres
    for e in sens.values():
        if e.get("categorie") == "nom propre":
            e["deja_connu_fr"] = None
    ecrire_json(DONNEES / "sens_verifies.json",
                {"_explication": "Sens vérifiés (méthode : cahier des charges, §13). Produit par pipeline/verification.py à partir de donnees/sens/.",
                 "mots": sens, "racines": racines_res})
    print(f"{len(sens)} mots, {len(racines_res)} racines")
    print(f"{len(problemes)} anomalie(s)" + (" :" if problemes else ""))
    for x in problemes:
        print("  -", x)


if __name__ == "__main__":
    if sys.argv[1] == "preparer":
        preparer(int(sys.argv[2]), int(sys.argv[3]))
    elif sys.argv[1] == "preparer_reste":
        preparer_reste(int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]))
    else:
        fusionner()
