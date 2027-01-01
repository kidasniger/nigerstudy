# PLAN - Niger Study

Mis à jour le 01/01/2027. En cas d’écart, le code fait foi.

**Consigne actuelle : les maquettes (téléphone et ordinateur) sont en cours de validation. Aucun code d’application avant le « oui » du propriétaire.**

## 1. Le projet
- Apprentissage avec IA, gratuit, pour élèves, étudiants et adultes. Slogan : Learn smarter. Remember longer.
- Versions web et Android. Langues : français, anglais, haoussa. Aucun tarif.
- Dépôt : `kidasniger/NigerStudy`, branche `main`. Paquet proposé : `com.kidas.nigerstudy`.
- Tout reste gratuit, sans carte bancaire.

## 2. Façon de travailler
- Réponses en français, courtes, une étape à la fois, une seule option recommandée.
- Lire les fichiers avant de les modifier. Avant tout push : relire les derniers commits et les fichiers concernés.
- Avant de coder : comparer la maquette au code ou décrire le plan, et attendre le « oui ».
- Modifications : script `.mjs` qui vérifie que chaque texte à remplacer existe exactement 1 fois, fait une sauvegarde, testé sur une copie.
- Le corps du commit devient les notes visibles dans l’appli.
- Dire si le Kotlin n’a pas été compilé. Dire ce qui est publié ou déployé.
- Rapport dans `JOURNAL.md` à chaque étape.
- Prévenir avant toute commande qui modifie une base ou déploie.
- Ne jamais demander de secret.

## 3. État actuel
- Maquettes HTML : `niger-study-telephone.html` et `niger-study-ordinateur.html` (IA et comptes simulés).
- Non testés : voix, balayage au doigt, mode sombre, anglais et haoussa écran par écran, vrai téléphone.
- Haoussa à faire relire.

## 4. Prochaines étapes
1. Valider les maquettes.
2. Figer la liste des fonctions (marquer `*` celles qui demandent un serveur).
3. Construire par petits lots, avec accord avant chaque lot.
