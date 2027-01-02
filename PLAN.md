# PLAN - Niger Study

Mis à jour le 02/01/2027. En cas d’écart, le code fait foi.

## 1. Le projet
- Apprentissage avec IA, gratuit, pour élèves, étudiants et adultes. Slogan : Learn smarter. Remember longer.
- Android natif d’abord (Kotlin, Jetpack Compose, aucune WebView), puis web.
- Firebase (Authentication, Firestore). Worker Cloudflare pour l’IA et les mises à jour.
- Mise à jour dans l’appli : même fonctionnement que The Hub.
- Langues : français, anglais, haoussa. Modes clair et sombre. Aucun tarif.
- Identité : logos SVG fournis (ni redessinés ni recolorés), orange #E05206, blanc, vert #0DB02B, police Noto Sans.
- Dépôt : `kidasniger/NigerStudy`, branche `main`. Paquet : `com.kidas.nigerstudy`.
- Dossier sur le téléphone (Termux) : `~/NigerStudy`.
- Tout reste gratuit, sans carte bancaire.
- Pas de mode invité dans l’appli mobile : un compte est nécessaire (écart voulu avec la maquette, pas de bouton « Explorer sans compte »).
- Les visiteurs sans compte auront une page web, limitée à la consultation : statistiques, recommandations, commentaires et critiques, etc.

## 2. Façon de travailler
- Réponses en français, courtes, une étape à la fois, une seule option recommandée.
- CHAQUE commande à coller commence par `cd ~/NigerStudy &&`, sans exception.
- Éviter les longs blocs à coller : mettre le script dans `scripts/` et donner une commande courte.
- `gh run view` et `gh run watch` : toujours fournir le numéro du run, jamais de choix interactif.
- Lire les fichiers avant de les modifier. Avant tout push : relire les derniers commits et les fichiers concernés.
- Avant de coder : décrire le lot et attendre le « oui ».
- Méthode écran par écran (décidée le 01/01/2027, reprise des accords du dépôt `my-page`) : on suit l’ordre numéroté du panneau Écrans de la maquette téléphone (1 Démarrage, 2 Accueil, 3 Inscription, 4 Connexion, 5 Mot de passe oublié, 6 Personnalisation, 7 Tableau de bord, 8 Révision, 9 Bibliothèque, 10 Assistant IA, 11 Profil, puis Import, Lecture, Résumé, Audio, Flashcards, Quiz, Carte mentale, Planning, Pomodoro, Progression, Réglages). Pour chaque écran : comparer la maquette au code, présenter les écarts au propriétaire, attendre son « oui », coder fidèlement (tailles, espacements, arrondis, pilules, boutons, textes, animations — pas seulement les couleurs), compiler, faire valider sur son téléphone en comparant sa capture au téléphone de la maquette, puis seulement passer à l’écran suivant. Ne jamais loger un écran là où il n’est pas dans la maquette.
- La pull request est présentée au propriétaire avant fusion ; fusion et lancement du build seulement sur son accord explicite pour cette étape.
- Modifications : script `.mjs` qui vérifie que chaque texte à remplacer existe exactement 1 fois, fait une sauvegarde, testé sur une copie.
- Le corps du commit devient les notes visibles dans l’appli.
- Dire si le Kotlin n’a pas été compilé. Dire ce qui est publié ou déployé.
- Rapport dans `JOURNAL.md` à chaque étape.
- Prévenir avant toute commande qui modifie une base ou déploie.
- Ne jamais demander de secret.

## 3. Lots (* = serveur)
1. Base : thème clair et sombre, 3 langues, navigation, mise à jour dans l’appli* — terminé
2. Comptes* et accueil du nouvel utilisateur — terminé
3. Tableau de bord et bibliothèque — en cours, écran par écran (voir §4)
4. Import de cours, résumés et quiz générés*
5. Flashcards avec répétition espacée, quiz, cartes mentales
6. Assistant IA*, lecture audio
7. Planning, Pomodoro, profil, synchronisation*

## 4. État d’avancement (02/01/2027)
Trois états distincts : validé sur le téléphone du propriétaire / codé, fusionné et buildé mais pas encore validé / pas encore fait. Un build réussi n’est pas une validation.

- Écrans 1 à 6 (Démarrage, Accueil, Inscription, Connexion, Mot de passe oublié, Personnalisation) : faits et **validés sur téléphone** en v1.0-b6, lot 2 terminé. Firebase réel : Authentication e-mail/mot de passe et profil Firestore `users/{uid}` fonctionnent en vrai (compte créé sur téléphone), règles publiées (chacun ne lit/écrit que son profil). Mise à jour dans l’appli testée sur téléphone. Écrans alignés sur la maquette (couleurs puis mesures exactes, PR n°2 et n°3).
- Écran 7 Tableau de bord : codé, fusionné (PR n°4), buildé (run n°7), APK **v1.0-b7** publié, **validé sur téléphone le 02/01/2027** par le propriétaire (« C’est conforme »). Vraies données de profil (prénom, objectif de minutes) ; états vides réels pour « À faire », série, semaine, planning et bibliothèque.
- Écran 8 Révision : codé, fusionné (PR n°5), buildé (run n°8), APK **v1.0-b8** publié, **validé sur téléphone le 02/01/2027** par le propriétaire. État vide réel : « Rien à réviser aujourd’hui », bouton « Parcourir la bibliothèque » vers l’onglet Cours.
- Écran 9 Bibliothèque : codé, poussé, fusionné (PR n°7, merge `1edf40f`), mais **build run n°9 échoué** : `Library.kt:66:19 Function 'public' exposes its 'internal' parameter type 'LibraryCourse'` ; aucune release v1.0-b9 publiée, écran **non validé**. Correctif codé en local (branche `correctif-ecran-9` : modèle `LibraryCourse` rendu public, comme `UserProfile`), **en attente de PR présentée, fusion, build et validation sur téléphone**. État vide réel : recherche, pilule « Tout » seule, « 0 cours », carte « Aucun résultat », bouton « Importer » en pointillés sans action (écran Import plus tard dans l’ordre) ; aucun faux cours, pas de badge « Données d’exemple » ; carte cours codée aux mesures de la maquette, non affichée sans données.
- Écran suivant : **10 Assistant IA**, après validation de l’écran 9.
- Pas encore fait : onglet IA affiche encore « Bientôt » ; profil partiel (statistiques, badges et matières absents, lots ultérieurs) ; import de cours, résumés, quiz, flashcards, assistant IA, audio, planning, Pomodoro : lots 4 à 7. Photo de profil Google / connexion Google : reportée à la demande du propriétaire le 02/01/2027 (la connexion reste e-mail + mot de passe, avatar = initiale).
- États vides réels, assumés : aucun cours, aucune carte, aucun compteur inventé. Activité, série de jours et semaine restent à 0 faute de source de données (aucun compteur local créé). Le bouton « Ajouter une tâche » du tableau de bord est présent sans action (planning au lot 7). Aucun badge « Données d’exemple », aucune mention démo, aucun mode invité (décisions du propriétaire).

## 5. À surveiller
- Maquettes non testées : voix, balayage, mode sombre, anglais et haoussa écran par écran.
- Haoussa à faire relire.
- Texte des conditions d’utilisation à rédiger (la case à cocher est conservée à l’inscription).
- Notification de nouvelle version : pas encore faite (le projet Firebase existe désormais).
- Notes de release : le workflow prend le corps du dernier commit ; après une fusion de PR, seul le titre du commit de fusion survit si son corps est vide. Mettre les notes de version dans le message de fusion, ou corriger le workflow si le propriétaire le souhaite (non décidé).
- Dépôt public alors que `MISE-A-JOUR.md` le dit privé : à aligner.
