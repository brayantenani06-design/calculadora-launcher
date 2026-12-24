set -eu
cd "$(dirname "$0")"
dest=../projeto/catalogo/msgr
mkdir -p "$dest"
cp index.html "$dest"
node_modules/.bin/esbuild app.js --bundle --target=chrome100 --minify --outfile="$dest/app.js"
cat node_modules/nostr-tools/LICENSE node_modules/@{noble,scure}/*/LICENSE > "$dest/NOTICE.txt"
