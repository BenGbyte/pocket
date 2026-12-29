# AUSZUG: das Ende von build-android.sh, automatisch erzeugt. Allein nicht lauffähig.
# Fester Signaturschlüssel: Nur so kann eine neue APK die installierte App aktualisieren (ohne Löschen).
# Der Schlüssel kommt aus dem GitHub-Secret POCKET_KEYSTORE (Base64-Text). GELD_KEYSTORE ist der alte Name dafür.
POCKET_KEYSTORE=${POCKET_KEYSTORE:-$GELD_KEYSTORE}
if [ -n "$POCKET_KEYSTORE" ]; then
  echo "$POCKET_KEYSTORE" | tr -d ' \r\n' | base64 -d > android/app/geld.keystore
  cat >> android/app/build.gradle <<'GRADLE'

android {
    signingConfigs {
        geld {
            storeFile file("geld.keystore")
            storePassword "android"
            keyAlias "androiddebugkey"
            keyPassword "android"
        }
    }
    buildTypes {
        debug { signingConfig signingConfigs.geld }
        release { signingConfig signingConfigs.geld }
    }
}
GRADLE
  echo "Signatur: fester Schlüssel aus dem Secret POCKET_KEYSTORE"
else
  echo "::warning::Secret POCKET_KEYSTORE fehlt – die APK bekommt einen zufälligen Schlüssel und kann die installierte App nicht aktualisieren."
fi

# Versionsnummer steigt mit jedem Build, damit Android die neue APK als Update erkennt
N=${GELD_NR:-${GITHUB_RUN_NUMBER:-1}}
VNM=$(sed -nE "s/.*[^A-Za-z]VN='([0-9.]+)'.*/\\1/p" index.html | head -1); [ -n "$VNM" ] || VNM=1.1
# Beta (GELD_BETA=1, siehe Workflow): Nummer liegt zwischen dieser und der nächsten Vollversion, damit beide sich gegenseitig ablösen können
VC=$((N * 10 + ${GELD_BETA:-0} * 5)); BN=$(sed -nE "s/.*const BETA=([0-9]+);.*/\\1/p" index.html | head -1); VX="$VNM.$N"; [ "${BN:-0}" -gt 0 ] && VX="$VNM-beta$BN.$N"
sed -i -E "s/versionCode [0-9]+/versionCode $VC/; s/versionName \"[^\"]*\"/versionName \"$VX\"/" android/app/build.gradle

npx cap sync android
cd android
chmod +x gradlew
if [ -n "$POCKET_KEYSTORE" ]; then ./gradlew assembleRelease; else ./gradlew assembleDebug; fi
cd ..
mkdir -p out
if [ -n "$POCKET_KEYSTORE" ]; then
  cp android/app/build/outputs/apk/release/app-release.apk out/geld-app.apk
else
  cp android/app/build/outputs/apk/debug/app-debug.apk out/geld-app.apk
fi
ls -la out
