set -eu
cd "$(dirname "$0")"
B=${BUILD_TOOLS:-/tmp/android-15}
J=${ANDROID_JAR:-/tmp/android-35/android.jar}
D=$(mktemp -d)
mkdir -p "$D/classes" "$D/data/app"
java -jar "${ECJ:-/tmp/ecj.jar}" -nowarn -1.8 -bootclasspath "$J:$B/core-lambda-stubs.jar" -d "$D/classes" Main.java
"$B/d8" --min-api 19 --lib "$J" --output "$D" "$D"/classes/br/lume/guest/*.class
keytool -genkeypair -keystore "$D/guest.jks" -storepass:env PASS -keypass:env PASS -alias guest -keyalg RSA -validity 5000 -dname CN=Guest
for app in foco lista; do
cat >"$D/AndroidManifest.xml" <<XML
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="br.lume.$app" android:versionCode="1" android:versionName="1.0"><uses-sdk android:minSdkVersion="19" android:targetSdkVersion="19"/><application android:label="${app^}" android:theme="@android:style/Theme.Holo.NoActionBar"><activity android:name="br.lume.guest.Main" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity></application></manifest>
XML
"$B/aapt" package -f -M "$D/AndroidManifest.xml" -I "$J" -F "$D/a.apk"
(cd "$D"; zip -q a.apk classes.dex)
"$B/zipalign" -f 4 "$D/a.apk" "$D/z.apk"
out="$D/data/app/br.lume.$app-1.apk"
"$B/apksigner" sign --ks "$D/guest.jks" --ks-pass env:PASS --v4-signing-enabled false --out "$out" "$D/z.apk"
"$B/apksigner" verify --verbose "$out"
chmod 644 "$out"
done
chmod 755 "$D/data/app"
truncate -s 160M "$D/apps.img"
mke2fs -q -F -b 4096 -t ext4 -O ^64bit,^metadata_csum,^orphan_file,^has_journal -E lazy_itable_init=0 -d "$D/data" "$D/apps.img"
gzip -c "$D/apps.img" > ../projeto/catalogo/vm/apps.bin
for keep in foco lista;do
  other=foco
  if [ "$keep" = foco ];then other=lista;fi
  cp "$D/apps.img" "$D/$keep.img"
  debugfs -w -R "rm /app/br.lume.$other-1.apk" "$D/$keep.img"
  gzip -c "$D/$keep.img" > "../projeto/catalogo/vm/$keep.bin"
done
