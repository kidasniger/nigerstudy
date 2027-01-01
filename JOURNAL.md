# JOURNAL ET PASSATION - Niger Study

Permet de reprendre le projet avec n’importe quelle IA ou personne. AUCUN secret ici.
La façon de travailler est dans `PLAN.md` (une seule source, pour éviter les contradictions).

## 1. Limites connues
- Maquettes seulement : pas de serveur, IA simulée.

## 2. Rapports d’étapes
Format : date, ce qui a été fait, résultat, difficultés, décision, suite.

### 2027-01-01 - Maquettes corrigées
- Fait : mode audio, textes manquants, titres, graphiques, carte mentale, bibliothèque, menu masqué avant connexion.
- Résultat : principaux écrans corrigés vérifiés en français, mode clair, sans erreur JavaScript.
- Suite : validation par le propriétaire.

## 3. Règle de mise à jour
Après CHAQUE étape : ajouter un rapport, mettre à jour `PLAN.md` si l’état change, commit, puis le dire au propriétaire.

### 2027-01-01 - Structure du projet
- Fait : dossiers maquettes, android, web ; plan mis à jour.
- Décision : Android natif (pas de WebView), Firebase.

### 2027-01-01 - Lot 1
- Fait : base Compose (thème, 3 langues, navigation), mise à jour dans l’appli, Worker /maj.
- À vérifier : compilation et rendu sur téléphone ; haoussa.
- Reste : déployer le Worker, définir la variable MAJ_URL, notification de nouvelle version (projet Firebase).

### 2027-01-01 - Worker et mise à jour
- Fait : Worker déployé par la liaison Git Cloudflare (dossier worker), secret RELEASES_TOKEN (expire dans 1 an), variable MAJ_URL.
- Résultat : mise à jour dans l’appli testée sur téléphone, OK.
- Reste : notification de nouvelle version (Firebase).
- Suite : lot 2.
