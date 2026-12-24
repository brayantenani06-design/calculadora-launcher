set -eu
cd "$(dirname "$0")"
B=${BUILD_TOOLS:-/tmp/android-15}
J=${ANDROID_JAR:-/tmp/android-35/android.jar}
D=$(mktemp -d)
mkdir "$D/classes"
java -jar "${ECJ:-/tmp/ecj.jar}" -nowarn -1.8 -bootclasspath "$J:$B/core-lambda-stubs.jar" -d "$D/classes" *.java
"$B/d8" --min-api 28 --lib "$J" --output "$D" "$D"/classes/br/lume/calc/*.class
"$B/aapt" package -f -M AndroidManifest.xml -S res -A catalogo -I "$J" -F "$D/app.apk"
(cd "$D"; zip -q app.apk classes.dex)
"$B/zipalign" -f 4 "$D/app.apk" "$D/aligned.apk"
K=${KEYSTORE:-/tmp/lume.jks}
: "${PASS:?Defina PASS}"
test -f "$K" || keytool -genkeypair -keystore "$K" -storepass:env PASS -keypass:env PASS -alias lume -keyalg RSA -validity 10000 -dname CN=Lume
"$B/apksigner" sign --ks "$K" --ks-pass env:PASS --out ../Calculadora.apk "$D/aligned.apk"
"$B/apksigner" verify --verbose ../Calculadora.apk
