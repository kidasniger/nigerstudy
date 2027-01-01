# Lancement du lot 1 : cd ~/NigerStudy && git pull --rebase && bash scripts/lot1.sh
set -e
R=kidasniger/NigerStudy
K=~/niger-study-cle
Z=~/storage/downloads/niger-lot1.zip
cd ~/NigerStudy
[ -f "$Z" ] || { echo "Zip introuvable : $Z"; exit 1; }

if [ ! -f $K/release.jks ]; then
  command -v keytool >/dev/null || pkg install -y openjdk-17
  mkdir -p $K
  head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n' > $K/mdp.txt
  keytool -genkeypair -keystore $K/release.jks -alias upload -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$(cat $K/mdp.txt)" -keypass "$(cat $K/mdp.txt)" -dname "CN=Niger Study"
fi
base64 -w0 $K/release.jks | gh secret set KEYSTORE_BASE64 -R $R
gh secret set STORE_PASSWORD -R $R < $K/mdp.txt
gh secret set KEY_PASSWORD -R $R < $K/mdp.txt

unzip -oq "$Z" -d .
git add -A
git diff --cached --quiet || git commit -m "Lot 1 : base de l'appli" -m "Theme clair et sombre, 3 langues, navigation, mise a jour dans l'appli"
git pull --rebase
git push

gh workflow run build-release.yml -R $R
sleep 10
ID=$(gh run list -R $R --workflow build-release.yml -L1 --json databaseId -q '.[0].databaseId')
gh run watch "$ID" -R $R --exit-status || gh run view "$ID" -R $R --log-failed | tail -n 60
