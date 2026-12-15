# Journal des modifications

La plus récente en haut. Chaque entrée dit ce qui a changé et pourquoi.

## 15/12/2026 — Phase 0 : mise en place du dépôt

- Création de la structure du projet : `docs/`, `pipeline/`, `donnees/`, `sources/` (ignoré par Git), `build/` (ignoré par Git).
- `CAHIER_DES_CHARGES.md` déplacé dans `docs/`, comme décidé avec l'utilisateur.
- Ajout de `CLAUDE.md` (consignes lues automatiquement par Claude Code), `AGENTS.md` (renvoi vers les mêmes consignes pour les autres outils), `docs/journal.md` (ce fichier), `docs/choix-a-valider.md`, `.gitignore`.
- Ajout de `LICENSE` : GPL-3.0, choisie par l'utilisateur (compatible avec les données GPL du Quranic Arabic Corpus).
- Mots à mots QUL français et anglais téléchargés par l'utilisateur après création de son compte, rangés dans `sources/qul/`. Empreintes MD5 vérifiées, identiques à celles affichées par QUL.

## 15/12/2026 — Avant la phase 0 (résumé de la journée)

- Cahier des charges rédigé, puis complété au fil des décisions : design, fonctionnement de chaque onglet (tour en QCM), « Ma liste » et « Garder », notation à 2 boutons, palettes Or / Émeraude / Couleurs du téléphone, sources des sens des racines.
- Maquette interactive publiée (Accueil, carte de révision, Coran, en 3 palettes) : https://claude.ai/artifact/3JG7bNk81xSokfdEJwvnXP
- Installés sur le PC avec winget : Android Studio 2026.2.3 et GitHub CLI 2.106.1. SDK Android mis à jour par l'assistant d'Android Studio, GitHub CLI connecté au compte de l'utilisateur.
- Script d'exploration `recherche/couverture.py` (courbes de couverture du Coran).
