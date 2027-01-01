# PLAN - Niger Study

Mis à jour le 01/01/2027. En cas d’écart, le code fait foi.

## 1. Le projet
- Apprentissage avec IA, gratuit, pour élèves, étudiants et adultes. Slogan : Learn smarter. Remember longer.
- Android natif d’abord (Kotlin, Jetpack Compose, aucune WebView), puis web.
- Firebase (Authentication, Firestore). Worker Cloudflare pour l’IA et les mises à jour.
- Langues : français, anglais, haoussa. Modes clair et sombre. Aucun tarif.
- Identité : logos SVG fournis (ni redessinés ni recolorés), orange #E05206, blanc, vert #0DB02B, police Noto Sans.
- Dépôt : `kidasniger/NigerStudy`, branche `main`. Paquet : `com.kidas.nigerstudy`.
- Tout reste gratuit, sans carte bancaire.

## 2. Façon de travailler
- Réponses en français, courtes, une étape à la fois, une seule option recommandée.
- Lire les fichiers avant de les modifier. Avant tout push : relire les derniers commits et les fichiers concernés.
- Avant de coder : décrire le lot et attendre le « oui ».
- Chaque écran est comparé à la maquette ; le propriétaire valide le lot sur son téléphone.
- Modifications : script `.mjs` qui vérifie que chaque texte à remplacer existe exactement 1 fois, fait une sauvegarde, testé sur une copie.
- Le corps du commit devient les notes visibles dans l’appli.
- Dire si le Kotlin n’a pas été compilé. Dire ce qui est publié ou déployé.
- Rapport dans `JOURNAL.md` à chaque étape.
- Prévenir avant toute commande qui modifie une base ou déploie.
- Ne jamais demander de secret.

## 3. Lots (* = serveur)
1. Base : thème clair et sombre, 3 langues, navigation
2. Comptes* et accueil du nouvel utilisateur
3. Tableau de bord et bibliothèque
4. Import de cours, résumés et quiz générés*
5. Flashcards avec répétition espacée, quiz, cartes mentales
6. Assistant IA*, lecture audio
7. Planning, Pomodoro, profil, synchronisation*
8. Mises à jour dans l’appli*

## 4. À surveiller
- Maquettes non testées : voix, balayage, mode sombre, anglais et haoussa écran par écran.
- Haoussa à faire relire.
