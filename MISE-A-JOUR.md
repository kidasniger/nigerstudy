# Système de mise à jour (repris de my-page)

1. `.github/workflows/build-release.yml` (manuel pour l’instant ; ajouter `push` sur `android/**` quand le projet existera) : APK signée, SHA-256, Release.
2. Le Worker (`GET /maj`, `GET /maj/apk`) lit la dernière Release du dépôt avec `RELEASES_TOKEN` (lecture seule).
3. L’appli lit `/maj` au démarrage, compare la version, télécharge et propose l’installation.

## Reste à faire quand le projet Android existera
- Copier depuis my-page `updater/AppUpdateManager.kt`, `updater/GitHubUpdateModels.kt`, `ui/components/AppUpdateDialog.kt`, puis changer le paquet, l’adresse du Worker, le nom du fichier APK.
- Reprendre aussi la permission d’installation et le FileProvider du manifeste, et `versionName`/`versionCode` dans `build.gradle.kts`.
- Brancher `handleMaj` et `handleMajApk` dans `worker/src/index.js`.
- Secrets GitHub : `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` (à créer AVANT la première version diffusée, sinon les mises à jour ne s’installeront pas), `GOOGLE_SERVICES_B64` si Firebase.
- Secret Worker : `RELEASES_TOKEN`. À son expiration, les mises à jour s’arrêtent.
- Dépôt privé : les compilations ont un quota mensuel gratuit.
