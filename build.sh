set -eu
source env.sh
mkdir -p build/{res,gen,classes10,dex10} private
SDK=tools/android-35/android.jar
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$SDK" --manifest AndroidManifest.xml --java build/gen -A assets -o build/unsigned.apk build/res.zip
javac --release 11 -cp "$CP:$SDK" -d build/classes10 src/*.java build/gen/community/wart/beta/R.java
jar cf build/code.jar -C build/classes10 .
java -Xmx3G -cp tools/android-15/lib/d8.jar com.android.tools.r8.R8 --release --min-api 30 --lib "$SDK" --pg-conf rules.pro --output build/dex10 build/code.jar tools/{crypto,bc,utils,qr}.jar >build/r8.log 2>&1 || { head -20 build/r8.log;exit 1; }
(cd build/dex10; zip -q -0 ../unsigned.apk classes*.dex)
zipalign -f -P 16 4 build/unsigned.apk build/aligned.apk
umask 077
if [ ! -e private/wart.p12 ];then
 openssl rand -hex 32 >private/pass
 keytool -genkeypair -keystore private/wart.p12 -storepass:file private/pass -alias wartbeta -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Wart Android Community Beta"
fi
apksigner sign --ks private/wart.p12 --ks-pass file:private/pass --out build/Wart-Android-Beta-0.12.apk build/aligned.apk
apksigner verify --verbose build/Wart-Android-Beta-0.12.apk
bash test/check-apk.sh build/Wart-Android-Beta-0.12.apk
