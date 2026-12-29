#!/bin/bash
set -eu
source env.sh
mkdir -p build/live
javac --release 11 -cp "$CP:tools/json.jar" -d build/live src/{Core,Network,Scan,BalanceLoop,AccountSave,AmountEdit}.java test/*.java
run(){ java -cp "build/live:$CP:tools/json.jar" "community.wart.beta.$@"; }
for t in qr pending balance; do run Community "$t"; done
for t in SaveAndInput Offline Upgrade QR Frames Recovery Refresh; do run "$t"; done
