#!/bin/bash
set -eu
# Inspect the signed artifact, not the unshrunk dependency used by JVM tests.
apk=$1
temp=$(mktemp -d)
trap 'rm -f "$temp"/classes*.dex; rmdir "$temp"' EXIT
unzip -qq -j "$apk" 'classes*.dex' -d "$temp"
dexdump "$temp"/classes*.dex | awk '
 /Class descriptor/ {inside=($0 ~ /Lcom\/google\/zxing\/ResultMetadataType;/)}
 inside && /name +:/ {method=($0 ~ /\047values\047/)}
 inside && method && /type +:/ && /\(\)\[Lcom\/google\/zxing\/ResultMetadataType;/ {ok=1}
 END {if(!ok){print "Missing ZXing ResultMetadataType.values() under expected name";exit 1}
 print "APK contains ZXing ResultMetadataType.values()"}'
