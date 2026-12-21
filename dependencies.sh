set -eu
mkdir -p tools
get(){ curl -fsSL "https://repo.maven.apache.org/maven2/$1" -o "tools/$2.jar"; }
get org/bouncycastle/bcprov-jdk18on/1.84/bcprov-jdk18on-1.84.jar bc
get com/google/zxing/core/3.5.3/core-3.5.3.jar qr
for name in crypto utils; do get org/web3j/$name/4.12.3/$name-4.12.3.jar "$name"; done
get org/json/json/20240303/json-20240303.jar json
shasum -a 256 -c deps.sha256
