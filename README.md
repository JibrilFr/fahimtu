# Fahimtu

Appli Android gratuite, sans compte, sans publicité et 100 % hors ligne, pour **apprendre les mots les plus fréquents du Coran** : en arabe, en français et en phonétique, avec des petits jeux et un onglet Coran où chaque mot se touche.

> Projet en cours de préparation. La phase 0 (préparation des données) est en cours ; l'appli elle-même n'est pas encore codée.

## Le principe

- **451 mots** suffisent pour comprendre **80 %** des mots du Coran, **1 074** pour 90 %, **1 956** pour 95 %. Ces chiffres sont calculés par nous à partir de la morphologie du Coran (voir `pipeline/`).
- Les sens français sont **vérifiés en croisant plusieurs sources** : c'est fait pour les 4 805 mots du Coran et leurs 1 651 racines.

## Organisation du dépôt

| Dossier | Contenu |
|---|---|
| `docs/` | Cahier des charges (toutes les décisions), journal des modifications, choix en attente de validation |
| `pipeline/` | Scripts Python qui préparent les données de l'appli (phase 0) |
| `donnees/` | Notre propre travail : sens vérifiés, explications des petits mots collés, corrections, noms des sourates |
| `recherche/` | Scripts d'exploration |

## Préparer les données

Il faut Python 3.10 ou plus récent ; le pipeline n'utilise que la bibliothèque standard.

```powershell
python pipeline/telecharger.py   # télécharge les sources publiques dans sources/
python pipeline/construire.py    # construit build/fahimtu.sqlite
```

Les mots à mots de QUL demandent un compte gratuit : voir [`pipeline/README.md`](pipeline/README.md).

## Sources et licences

Le code est sous licence **GPL-3.0** (voir `LICENSE`). Chaque source de données garde sa propre licence : voir [`CREDITS.md`](CREDITS.md).
