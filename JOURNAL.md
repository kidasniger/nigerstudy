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

### 2027-01-01 - Lot 2 (code, branche lot-2-comptes)
- Fait : accueil sans mode invité ni mentions démo/exemple (logo, slogan, illustration, 3 atouts, choix de langue), inscription (nom, e-mail, jauge de force du mot de passe, confirmation, case des conditions), connexion (« se souvenir de moi » : session fermée au prochain démarrage à froid si décoché), mot de passe oublié par e-mail Firebase, personnalisation en 4 étapes passables (niveau, matières, objectif quotidien, date d'examen facultative), profil Firestore `users/{uid}`, déconnexion dans l'onglet Profil. Erreurs Firebase traduites en français, anglais et haoussa ; thèmes clair et sombre ; mise à jour dans l'appli du lot 1 préservée.
- Technique : dépendances Firebase (BOM 33.7.0, Auth, Firestore) ; plugin google-services appliqué seulement si `android/app/google-services.json` existe, sinon l'appli compile et affiche un avis « comptes pas encore activés » au lieu de planter. Règles dans `firestore.rules` à la racine : chacun ne lit/écrit que son propre `users/{uid}`, tout le reste refusé.
- Résultat : code écrit sur la branche locale `lot-2-comptes`, rien poussé sur GitHub, rien déployé. Kotlin NON compilé localement (pas de JDK ni de SDK Android sur la machine de travail) : GitHub Actions servira de vérification.
- Reste : créer le projet Firebase, déposer `google-services.json` (secret GitHub `GOOGLE_SERVICES_B64`, déjà prévu par le workflow, ou fichier dans `android/app/`), activer Authentication e-mail/mot de passe, publier `firestore.rules`, pousser, compiler via GitHub Actions, valider sur téléphone. Haoussa à faire relire. Texte des conditions d'utilisation à rédiger (case conservée).

### 2027-01-01 - Projet Firebase créé
- Fait : projet Firebase « Niger Study » (ID `niger-study`) créé sur l'offre gratuite Spark, sans carte bancaire, Analytics désactivé. Application Android `com.kidas.nigerstudy` enregistrée, `google-services.json` téléchargé. Authentication e-mail/mot de passe activée (lien sans mot de passe désactivé). Firestore créé en mode production, emplacement `europe-west1`, règles publiées : chacun ne lit/écrit que son propre `users/{uid}`, tout le reste refusé.
- Reste : fournir `google-services.json` au build (secret GitHub `GOOGLE_SERVICES_B64`), pousser la branche `lot-2-comptes`, compiler via GitHub Actions, valider sur téléphone.

### 2027-01-01 - Correction des couleurs selon la maquette
- Fait : le propriétaire a envoyé des captures de la v1.0-b4 (accueil, inscription, connexion, mot de passe oublié) : cartes gris-violet, bordures de champs presque invisibles, bouton secondaire presque invisible. Cause : les rôles de couleur Material3 non définis dans le thème gardaient leurs valeurs par défaut lavande.
- Correction (branche `correction-couleurs-maquette`) : tous les rôles Material3 définis depuis les palettes claire et sombre de la maquette (fond, surfaces et conteneurs, bordures, orange/vert, erreur, inverse, voile) ; cartes blanches bordées rayon 20dp ; champs fond surface, bordure border-strong, focus primary-strong ; boutons secondaires fond surface bordés ; liens en encre orange ; cases à cocher, chips, badge « 100 % gratuit », jauges (piste surface-3), barre d'onglets (surface, sélection primary-soft/primary-ink), interrupteur vert, feuille de mise à jour et fond des écrans d'authentification alignés sur la maquette, en clair et en sombre.
- Résultat : code corrigé en local, rien poussé. Kotlin NON compilé localement (pas de JDK ni de SDK Android) : GitHub Actions servira de vérification après push.
- Reste : pousser, ouvrir la PR, fusionner, lancer le build, valider les écrans sur téléphone.

### 2027-01-01 - Correction des écrans selon la maquette (pas seulement les couleurs)
- Fait : le propriétaire a relevé, capture v1.0-b5 à l'appui, que l'écran de personnalisation ne correspondait pas à celui de la maquette (titre trop grand, « Passer » orange, barre de progression à point, carte trop arrondie/espacée, choix rectangulaires, bouton « Suivant » pilule grise sans flèche, « Se déconnecter » en trop). Il a approuvé la correction de tous les écrans du lot 2.
- Correction (branche `ecrans-selon-maquette`) : composants recopiés du CSS de `maquettes/niger-study-telephone.html` dans `Theme.kt` (carte rayon 20 bordée ombrée, boutons rayon 14 hauteur 48 désactivés en opacité 0,45, chips pilules hauteur 40, badge 22, case 22 rayon 7 cochée verte, liens 13,5, barres 6px sans point, icônes au trait redessinées en Canvas, typographie Noto Sans embarquée aux tailles de la maquette). Écrans alignés : splash (logo 250, slogan 17, bandeau à motifs, 3 points, 1750 ms), accueil (hero padding 26/20/22, slogan 21, badge « 100 % gratuit », illustration hero 300, atouts padding 14 icônes 42 rayon 13), inscription/connexion (carte padding 22/20, logo 200, titre 22 centré, champs label 13 au-dessus, boîte 50 rayon 14 bordure 1,5, icônes 20, œil 36, anneau de focus, erreurs 12,5 avec icône, jauge 6px), mot de passe oublié sans logo et écran « envoyé » selon la maquette, personnalisation 4 étapes (logo 120, « Passer » discret, titre 22, barre 6px, étape 12, carte padding 16, h2 18, chips pilules, Retour/Suivant avec chevrons, Commencer vert avec coche, « Se déconnecter » retiré), barre d'onglets 66px (icônes 22, labels 10,5, sélection primary-soft/primary-ink), profil (avatar 72, cartes padding 16, interrupteur 50x30 vert, déconnexion en ligne danger-soft), feuille de mise à jour alignée sur les composants (rayon 24, padding 22, progression 8px). Aucun texte FR/EN/HA, aucune logique Firebase, aucune navigation modifiés.
- Écarts assumés : bouton « Importer » de la barre d'onglets non ajouté (fonction du lot 4) ; badges d'exemple/démo et mode invité de la maquette absents (décisions antérieures) ; ombres Compose approximatives ; illustration hero redessinée en Canvas, proche mais pas vectoriellement identique ; marge de 14dp entre le texte d'étape et la carte de personnalisation (le CSS n'en prévoit pas, illisible sans).
- Résultat : code corrigé en local, rien poussé. Kotlin NON compilé localement (pas de JDK ni de SDK Android) : GitHub Actions servira de vérification après push.
- Reste : pousser, ouvrir la PR, fusionner, lancer le build, valider les écrans sur téléphone en clair et sombre.

### 2027-01-01 - Méthode écran par écran et écran Tableau de bord
- Décision : le propriétaire a fait lire les accords du dépôt `my-page` et demandé d'appliquer la même méthode à NigerStudy : écran par écran dans l'ordre de la maquette, comparer, présenter les écarts, attendre son « oui », coder fidèlement, compiler, valider sur téléphone, écran suivant. Le lot 2 (v1.0-b6) est validé sur téléphone.
- Écran fait (branche `ecran-tableau-de-bord`, accord du propriétaire) : tableau de bord de l'onglet Accueil selon la maquette téléphone — titre « Tableau de bord », avatar initiale + « Bonjour/Bonsoir, prénom » (avant/après 17 h) + date dans la langue de l'appli, carte « Rien à faire — reviens demain ! » avec illustration illuDone redessinée en Canvas et bouton « Parcourir la bibliothèque » vers l'onglet Cours, carte Objectif du jour (anneau 116 trait 10, 0 sur l'objectif choisi à la personnalisation, désormais lu depuis le profil Firestore `goalMinutes`), carte Série de jours (flamme, 0 jour, 7 points), carte Cette semaine (badge minutes étudiées, 7 barres à 0), carte Planning du jour (« Aucune tâche aujourd'hui », bouton « Ajouter une tâche » présent sans action, planning au lot 7), carte Ma bibliothèque (« Tout voir » vers l'onglet Cours, état vide réel sans cours). Animations d'entrée en cascade (320 ms, délai 26 ms), anneau et barres animés, clair et sombre, FR/EN/HA (textes de la maquette). Pas de carte Outils (maquette ordinateur seulement), aucun faux cours.
- Résultat : code écrit en local, rien poussé. Kotlin NON compilé localement (pas de JDK ni de SDK Android) : GitHub Actions servira de vérification après push.
- Reste : pousser, ouvrir la PR, fusionner, lancer le build, valider l'écran sur téléphone en clair et sombre, puis écran suivant (bibliothèque).

### 2027-01-02 - Écran 8 Révision (méthode écran par écran)
- Ordre : le propriétaire a rappelé de suivre le chiffre du panneau Écrans de la maquette. Après le 7 Tableau de bord, l'écran suivant est le 8 Révision (la bibliothèque est le 9). Accord du propriétaire pour coder l'écran 8.
- Écran fait (branche `ecran-8-revision`) : onglet Révision selon la maquette téléphone — titre de barre « Révision du jour », carte vide `.empty` (padding 30/18, écart 6) avec illustration illuDone(160) réutilisée du tableau de bord, « Rien à réviser aujourd'hui » 16,5 gras, « Tes cartes reviendront demain. Tu peux aussi étudier de nouvelles leçons. » 13,5 muted largeur max 34ch, bouton primaire « Parcourir la bibliothèque » (marge haute 10) vers l'onglet Cours. État vide réel : aucune carte, aucun cours, donc pas de carte « Points faibles » (textes préparés dans les strings FR/EN/HA, non affichés) et aucune session de révision (flashcards à un lot ultérieur). Animation d'entrée de la maquette, clair et sombre, FR/EN/HA (textes de la maquette). Autres onglets inchangés, aucune base touchée.
- Résultat : code écrit en local, rien poussé. Kotlin NON compilé localement (pas de JDK ni de SDK Android) : GitHub Actions servira de vérification après push.
- Reste : pousser, ouvrir la PR, fusionner, lancer le build, valider l'écran sur téléphone en clair et sombre, puis écran 9 Bibliothèque.

### 2027-01-02 - Plan mis à jour et état réel
- Constat du propriétaire : il a demandé si tout ce qui a été fait jusqu'ici est fonctionnel et si le plan est mis à jour à chaque fois. Réponse honnête : `JOURNAL.md` avait un rapport par étape, mais `PLAN.md` datait du 01/01/2027 et ne reflétait ni la méthode écran par écran numérotée ni l'avancement ; les entrées des écrans 7 et 8 disaient encore « rien poussé » alors qu'ils étaient fusionnés et buildés. Corrigé par la présente entrée et la mise à jour de `PLAN.md` (nouvelle section « État d'avancement », méthode écran par écran écrite, à surveiller complété).
- Correction écran 7 Tableau de bord : poussé, PR n°4 fusionnée dans `main` (merge `e5575a4`), build run n°7 réussi, APK v1.0-b7 publié. Validation sur téléphone encore en attente (capture à comparer à la maquette).
- Correction écran 8 Révision : poussé, PR n°5 fusionnée dans `main` (merge `e6d40cf`), build run n°8 réussi, APK v1.0-b8 publié. Validation sur téléphone encore en attente.
- État réel, en trois catégories. Validé sur téléphone : écrans 1 à 6 (v1.0-b6, lot 2 terminé), compte Firebase créé en vrai (Auth + profil Firestore), mise à jour dans l'appli. Codé, fusionné et buildé mais pas encore validé : écran 7 (v1.0-b7) et écran 8 (v1.0-b8), tous deux en états vides réels. Pas encore fait : écran 9 Bibliothèque (suivant), onglets Cours et IA encore « Bientôt », profil partiel, lots 4 à 7 (import, résumés, quiz, flashcards, assistant IA, audio, planning, Pomodoro). Activité, série et semaine à 0 faute de source ; bouton « Ajouter une tâche » sans action.
- Règle rappelée : après chaque étape, rapport ici, `PLAN.md` mis à jour si l'état change, et distinguer toujours validé téléphone / seulement buildé / pas encore fait.
- Suite : valider les écrans 7 et 8 sur téléphone, puis écran 9 Bibliothèque.

### 2027-01-02 - Écrans 7 et 8 validés, écran 9 Bibliothèque codé
- Validation : le propriétaire a validé les écrans 7 Tableau de bord (v1.0-b7) et 8 Révision (v1.0-b8) sur son téléphone (« C'est conforme on passe au 9 »). Photo de profil Google / connexion Google : proposée, reportée à sa demande (« on laisse la photo et la connexion Google après ») ; l'authentification reste e-mail + mot de passe, l'avatar affiche l'initiale.
- Écran fait (branche `ecran-9-bibliotheque`, accord du propriétaire) : onglet Cours selon la maquette téléphone — titre de barre « Bibliothèque », recherche `.input-wrap` (hauteur min 50, rayon 14, bordure 1,5, icône loupe 20, placeholder « Rechercher un cours, une matière… », focus bordure primary + anneau primary-soft, marge bas 2), pilules `.chip-sm` défilantes (marge 12/4, écart 8) avec « Tout » seule sélectionnée, compteur « 0 cours » (marge 10/8, côtés 2, sans badge « Données d'exemple »), carte vide `.empty` (padding 30/18, illustration illuBook(150) redessinée en Canvas, « Aucun résultat », « Essaie un autre mot, ou importe un nouveau cours. »), bouton « Importer » `.import-cta` en pointillés (hauteur min 56, rayon 16, bordure 2 pointillée, icône upload 22, marge haut 6) présent sans action (écran Import plus tard dans l'ordre). État vide réel : aucun faux cours ; la recherche et les pilules filtrent déjà la liste (vide) sur titre et matière, et la carte cours `.list-item.course-item` (padding 13/14, rayon 16, icône 42 rayon 13, titre 14,5, sous-titre matière · pages · cartes, progression hauteur 8 verte + pourcentage, badge vert chevron) est codée aux mesures de la maquette, non affichée sans données. Icônes loupe et upload ajoutées au trait (viewBox 24) dans `Theme.kt`. Animation d'entrée `.anim-tab` (320 ms, délai 26 ms), clair et sombre, FR/EN/HA (textes de la maquette). Autres onglets inchangés, aucune base touchée, auth et avatars non touchés.
- Écarts assumés : pointillés du bouton Importer approchés en Compose (tirets 7/5), illustration et ombres approximatives comme les écrans précédents, largeur max du texte vide 34ch convertie en ≈252 dp.
- Résultat : code écrit en local, rien poussé. Kotlin NON compilé localement (pas de JDK ni de SDK Android) : GitHub Actions servira de vérification après push.
- Reste : pousser, ouvrir la PR et la présenter, fusionner et lancer le build sur accord explicite, valider l'écran sur téléphone en clair et sombre, puis écran 10 Assistant IA.

### 2027-01-02 - Écran 9 : build run n°9 échoué, correctif codé
- Fait : écran 9 Bibliothèque poussé et fusionné (PR n°7, merge `1edf40f`), build GitHub Actions run n°9 lancé.
- Résultat : **échec de compilation**, erreur exacte `Library.kt:66:19 Function 'public' exposes its 'internal' parameter type 'LibraryCourse'` : `LibraryScreen` est publique (comme les autres écrans) mais son paramètre `List<LibraryCourse>` exposait le modèle déclaré `internal`. Aucune release v1.0-b9 publiée ; écran 9 non validé, rien à tester sur téléphone pour l'instant.
- Correctif (branche locale `correctif-ecran-9`, depuis `ecran-9-bibliotheque`) : modèle `LibraryCourse` rendu public (retrait du mot-clé `internal`), comme `UserProfile` exposé par `DashboardScreen` ; ses propriétés sont toutes de types publics (`String`, `Int`, `NigerIconKind`). Aucun autre changement de code ; vérification qu'aucune autre exposition public/internal ne subsiste dans `Library.kt`. Kotlin toujours NON compilé localement (pas de JDK ni de SDK Android) : le prochain build GitHub Actions servira de vérification.
- Reste : pousser, ouvrir la PR du correctif et la présenter, fusionner et lancer le build sur accord explicite, valider l'écran 9 sur téléphone en clair et sombre, puis écran 10 Assistant IA.
