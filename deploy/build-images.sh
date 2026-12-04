#!/usr/bin/env bash
# Construit les trois images SYGEFE et les enregistre en fichiers .tar à déposer dans le
# répertoire des images du serveur interne. À lancer depuis la racine du dépôt :
#   deploy/build-images.sh 1.0.0
# Produit deploy/out/<version>/ : sygefe-app-<version>.tar, sygefe-nginx-<version>.tar,
# sygefe-admin-<version>.tar, docker-compose.yml, .env.example et SHA256SUMS.
set -euo pipefail

VERSION="${1:?Usage : deploy/build-images.sh <version>   (ex. 1.0.0)}"
case "$VERSION" in
  *[!0-9A-Za-z.-]*) echo "Version invalide : $VERSION" >&2; exit 1 ;;
esac

cd "$(dirname "$0")/.."
OUT="deploy/out/$VERSION"
mkdir -p "$OUT"

for image in app nginx admin; do
  echo "== sygefe-$image:$VERSION"
  docker build --pull -f "deploy/$image/Dockerfile" -t "sygefe-$image:$VERSION" .
  docker save -o "$OUT/sygefe-$image-$VERSION.tar" "sygefe-$image:$VERSION"
done

cp deploy/docker-compose.yml deploy/.env.example "$OUT/"
(cd "$OUT" && sha256sum ./*.tar docker-compose.yml .env.example > SHA256SUMS)

echo
echo "Livraison prête : $OUT"
ls -lh "$OUT"
