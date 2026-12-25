# WART Wallet for Android · Beta 0.12

An unofficial community wallet for Warthog Legacy mainnet on Android 11 and newer. It supports multiple accounts, local signing, QR payments, encrypted backups and optional biometric approval.

**This beta can send real funds.** It has not been independently audited. Use a disposable account and keep valuable private keys out of this build.

[Download the signed APK](https://github.com/AThunderA/wart-wallet-android/releases/download/v0.12.0-beta/Wart-Android-Beta-0.12.apk) · [Release notes and files](https://github.com/AThunderA/wart-wallet-android/releases/tag/v0.12.0-beta) · [Checksums](SHA256SUMS.txt)

## What's new in Android 0.12

- Password wallets can send directly after unlock. Anyone with access to an unlocked wallet can send. The app retains the wallet password in memory until lock. Enable **Manage → Security settings → Require wallet password before sending** to require re-entry for standard sends.
- **Full review** brings back the separate review screen, custom fees and an extra device check. Screen-lock accounts still require device authentication.
- Screenshot blocking is off by default on ordinary wallet screens. Existing explicit preferences are preserved. Password and private key screens stay protected.
- Automatic fees up to and including **0.3 WART per transfer** no longer trigger the old percentage or node-ratio checks. Higher automatic fees stop the transfer. Higher custom fees require confirmation. The app still checks the balance, transfer rules and final quote.

Back up before upgrading. Offline tests and APK signature checks passed. Physical-device testing remains outstanding. This unaudited beta sends real mainnet funds. Use test accounts only.

## Preview (0.10)

![Wallet, Send and Review in dark mode](docs/Wart-0.10-dark.png)

[Light mode preview](docs/Wart-0.10-light.png) · These are layout previews with sample data. Actual screens vary by device.

## Installation and testing

Back up existing accounts before updating. Compare the APK SHA-256 with the checksums above. Open the APK on your phone and follow Android's installer prompts. If the signature conflicts with an existing installation, stop and check your backup before making any changes.

The signing certificate SHA-256 is `df2d3f22f9d838065277c44641d1e4719decdfd390e22298dc00d9776c4c9621`.

This build keeps the QR metadata required by Android in the signed APK. Offline tests and the APK packaging check passed. Camera and gallery address entry still need confirmation on physical devices. Verify the entire recipient address before signing. Report issues with your device model, Android version and exact error. Never post private keys, passwords or wallet backups.

## Using the wallet

1. Create or import with a wallet password (8+ characters) or leave both fields empty to protect a random vault secret with an Android Keystore key requiring the device credential. The latter requires a secure phone lock. Removing the lock, uninstalling, clearing data, losing this device or resetting it may permanently prevent access. A device credential is not portable.
2. Choose optional biometric unlock at the end of setup. Back up your wallet immediately. Your private key, your wallet! Write all 64 hexadecimal characters offline in order. Never share them. Copying risks clipboard history, keyboard and device sync exposure. The app tries to clear its own clipboard item after 30 seconds but cannot guarantee deletion. The private key screen blocks screenshots and locks after 60 seconds or on leaving. Restore via Import private key. Acknowledging backup only dismisses the reminder and does not verify recovery.
3. Encrypted file backups are optional. Manage → Back up wallet offers WRT3 export. Screen-lock accounts require a separate file password. Password accounts use their wallet password. Keep the file and password separate. Verify the file from the account picker. Neither sending nor receiving requires file export. No seed phrase is generated.
4. The visible Wallet page refreshes on entry, on resume and 30 seconds after each response. Refresh also works manually. Leaving the page stops new polls. In-flight reads may finish but stale results are discarded. By default, each refresh checks two public nodes. History uses one. These services learn your queried address and IP. Manage lets you select a read-only custom HTTPS origin. Its balance and history are unverified. Switch back to built-in nodes to pay. Auto uses the higher minimum. Custom fees require exact precision and extra confirmation if high. Max subtracts the fee.
5. Screen-lock accounts authorize payments with their device credential. Password accounts default to immediate sending from the unlocked session. The vault password is retained in memory for this session and cleared on lock. Enable Require wallet password before sending to require re-entry for standard sends. Security settings → Full review restores the separate review screen, manual fees and extra device verification for password sends. Biometric sending remains optional. Pending checks run on Wallet and Pending while the app is active. It does not place private keys in secure hardware.
6. Backup, transfer limits, whitelists and pending state are separate on each device. The Android beta imports WRT3 .wartbackup, not the older .wart format. Desktop transfer rules do not apply here. If a payment times out, check its hash and do not resend. If both nodes return not found, manual release requires over 8300 blocks since the pin (or the first missing check on 0.1 holds), matching chain data, device authentication and wallet password. Verify independently before release. Do not uninstall or clear data to work around a hold.

## Security settings

Manage → Security settings applies per account on this device. Confirming the final eight recipient characters is off by default. Background lock defaults on. Screenshot blocking defaults off. Password and private key screens remain protected. Automatic lock runs 2, 5 or 15 minutes from unlock or changing the timer, including background time. Above 0.3 WART automatic fees are blocked and custom fees require confirmation.

## QR and biometric options

Send → Scan QR opens the rear camera. From image opens the system file picker and keeps the current session until timeout. After expiry or process recreation unlock again to resume. Normal and inverted QR images are supported. Tap the preview to focus. The frame counter shows input reaching the decoder. Local decoding accepts a plain WART address or the same address with a wart: or warthog: prefix. Parameters and links are rejected. Verify the complete address independently. No amount or fee is taken from the QR.

Manage → Biometric settings offers separate account-specific unlock and send options, off by default. Each wraps the vault secret with a separate Android Keystore AES-GCM key requiring strong biometric authentication per use. Any enrolled strong biometric may qualify. Only enable on a personal device. Biometric sign & send authorizes immediate signing after the checks, without another password prompt, for any amount permitted by your transfer rules. Use a cap and allowlist. Keep a private key backup. Changing it disables both options. If enrollment changes, use your usual login and disable then enable each option again.

## Updating from 0.1–0.9

Back up each account before updating in place. Keep app data. Transfer rules are optional. Accounts without saved rules have no user-defined payment cap or recipient restrictions. Existing rules still apply. Configure them in Manage → Transfer rules. Blank fields mean all recipients and no cap. The cap includes fees. Password changes do not invalidate old backups. Export a fresh file to use your new password. The account picker offers light/dark mode and standalone backup verification. Account labels are visible while locked.

## Local builds

JDK 17 at tools/jdk/Contents/Home, Android SDK 35 android.jar at tools/android-35/android.jar and Google build tools 35 at tools/android-15/ (adjust env.sh and build.sh for local paths). Run bash dependencies.sh then bash build.sh. Build in a clean directory. The first build generates a private development signing identity in private/. Keep that directory out of version control. A fresh signing identity cannot update an existing install.

Offline JVM checks (bash):
```
source env.sh
javac --release 11 -cp "$CP:tools/json.jar" -d build/live src/{Core,Network,Scan,BalanceLoop}.java test/*.java
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.Offline
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.Upgrade
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.QR
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.Frames
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.Recovery
java -cp "build/live:$CP:tools/json.jar" community.wart.beta.Refresh
```
test/Live.java uses public historical data only. Optional test/parity.py requires the separate Mac wallet.py, signer.dylib and Python dependencies at ../v3. It uses throwaway keys only.

Libraries: Bouncy Castle (MIT), ZXing and web3j (Apache 2.0); org.json for JVM checks only. Warthog brand-kit artwork, Montserrat under assets/OFL.txt. Community build with no endorsement from Warthog Network.

## Scanner regression tests

A QR containing only WART-QR-TEST-09 is a local test marker. Both inputs should display "QR test passed. No payment address." and leave Recipient blank. For independent fixtures, install Python qrcode and Pillow, run python3 test/macqr.py and then run the following after the offline build.

```
java -cp "build/live:$CP" community.wart.beta.MacQR build/fixtures/*.png
```
