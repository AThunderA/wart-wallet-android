# WART Wallet for Android

An unofficial wallet for the **Warthog Legacy mainnet**. Manage multiple accounts, receive WART by QR code, sign transfers on your phone and export encrypted backups.

**[Download Beta 0.14 for Android 11+ (APK, 649 KB)](https://github.com/AThunderA/wart-wallet-android/releases/download/v0.14.0-beta/Wart-Android-Beta-0.14.apk)** · [Release notes](https://github.com/AThunderA/wart-wallet-android/releases/tag/v0.14.0-beta) · [SHA-256 checksums](SHA256SUMS.txt)

> [!WARNING]
> This pre-release sends real WART. Use a disposable test account. Offline regression tests passed, but physical-device testing of 0.14 and an independent security audit are still pending. Never share a private key, password or wallet backup in an issue.

## What changed in 0.14

Preserve decimal commas and reject invalid amount edits. Save account and screen-lock settings together. Reject conflicting QR recipients. Show zero confirmations and new account balances correctly. Offline regression tests passed. Physical-device storage failures and camera behavior still need testing.

## Payment features

| Feature | What you’ll see |
| --- | --- |
| Payment review | Check the full recipient address, amount, network fee and total before you confirm. Cancelling review keeps your entries. |
| Biometric sending | One send button. When biometric sending is enabled, confirmation requires a strong biometric. |
| Fee changes | The wallet retries failed fee lookups. A changed automatic fee returns you to the form for fresh approval. |
| Transfer status | The submission receipt shows your transaction ID. Follow progress from **0/2** to **2/2** across two nodes. |
| Navigation and locking | Back returns to the previous step in the payment flow. Auto-lock measures inactivity. |

## Install or update

1. Back up each account before updating. Keep the existing app and its data.
2. Download the signed APK above and compare its SHA-256 with the first entry in [SHA256SUMS.txt](SHA256SUMS.txt).
3. Open the APK on Android and install it over the existing version. If Android reports a signature conflict, stop and check your backup before making changes.

<details>
<summary>Verify the APK and signing certificate</summary>

```sh
shasum -a 256 Wart-Android-Beta-0.14.apk
apksigner verify --print-certs Wart-Android-Beta-0.14.apk
```

**APK SHA-256**  
`b59a9f96f69ce9ad0759ee76b2d4e2ed78a7364aae33d96fef6bd63ddd726e60`

**Signing certificate SHA-256**  
`df2d3f22f9d838065277c44641d1e4719decdfd390e22298dc00d9776c4c9621`

</details>

## Send WART

1. Open **Wallet → Send**. Enter the amount and paste the address, scan a QR code or select **From image**. A QR code supplies only the address.
2. Check the live fee and total. **Max** reserves the fee. Automatic pricing uses the higher of the two node minimums and pauses above **0.3 WART**. Full review allows custom fees, with extra confirmation above that threshold.
3. Tap **Send WART** and check the full address and total. **Confirm** can authorize an immediate payment from an unlocked password wallet with default settings. Screen-lock accounts use device credentials unless biometric sending is enabled.
4. Keep the transaction ID. **Submitted** means the node acknowledged the payment. **2/2** means both nodes verified at least two confirmations.

> [!IMPORTANT]
> If the submission result is unknown, open **Wallet → Pending** and check the transaction ID. Do not resend, uninstall the app or clear its data. The wallet retries status checks automatically. It never automatically resends a payment.

## Choose your security settings

Open **Manage → Security settings** for the current account on this phone.

| Setting | Default | Effect |
| --- | --- | --- |
| Require wallet password before sending | Off | Requests the wallet password for standard password-account sends. |
| Biometric settings | Off | Enable unlock and sending separately. Biometric sending takes priority over the standard password prompt. |
| Full review | Off | Adds a dedicated review screen, custom fees and device verification for standard password-account sends. |
| Confirm last 8 recipient characters | Off | Requires you to enter the end of the recipient address. |
| Transfer rules | No limits | Set a per-payment cap including fees and an allowlist of up to eight addresses. |
| Lock when leaving the app | On | Locks on leaving, with an exception for the QR image picker while the session remains valid. |
| Auto-lock | 2 minutes | Choose 2, 5 or 15 minutes of inactivity. Background time counts. |
| Block screenshots | Off | Password and private-key screens stay protected. |

## Account setup and recovery

1. Create or import with a wallet password (8+ characters) or leave both fields empty to protect a random vault secret with an Android Keystore key requiring the device credential. The latter requires a secure phone lock. Removing the lock, uninstalling, clearing data, losing this device or resetting it may permanently prevent access. A device credential is not portable.
2. Choose optional biometric unlock at the end of setup. Back up your wallet immediately. Your private key, your wallet! Write all 64 hexadecimal characters offline in order. Never share them. Copying risks clipboard history, keyboard and device sync exposure. The app tries to clear its own clipboard item after 30 seconds but cannot guarantee deletion. The private key screen blocks screenshots and locks after 60 seconds or on leaving. Restore via Import private key. Acknowledging backup only dismisses the reminder and does not verify recovery.
3. Encrypted file backups are optional. Manage → Back up wallet offers WRT3 export. Screen-lock accounts require a separate file password. Password accounts use their wallet password. Keep the file and password separate. Verify the file from the account picker. Neither sending nor receiving requires file export. No seed phrase is generated.

Password changes do not invalidate older backups. Export a new file after changing your password. Keep account labels private if needed, as they remain visible on the locked account picker.

<details>
<summary>Node privacy and pending transfers</summary>

The visible Wallet page refreshes on entry, on resume and 30 seconds after each response. Refresh also works manually. Leaving the page stops new polls. In-flight reads may finish but stale results are discarded. By default, each refresh checks two public nodes. History uses one. These services learn your queried address and IP. Manage lets you select a read-only custom HTTPS origin. Its balance and history are unverified. Switch back to built-in nodes to pay.

Backup, transfer limits, whitelists and pending state are separate on each device. The Android beta imports WRT3 .wartbackup, not the older .wart format. Desktop transfer rules do not apply here. If a payment times out, check its hash and do not resend. If both nodes return not found, manual release requires over 8300 blocks since the pin (or the first missing check on 0.1 holds), matching chain data, device authentication and wallet password. Verify independently before release. Do not uninstall or clear data to work around a hold.

</details>

<details>
<summary>QR scanning and biometric enrollment</summary>

Send → Scan QR opens the rear camera. From image opens the system file picker and keeps the current session until timeout. After expiry or process recreation unlock again to resume. Normal and inverted QR images are supported. Tap the preview to focus. The frame counter shows input reaching the decoder. Local decoding accepts a plain WART address or the same address with a wart: or warthog: prefix. Parameters and links are rejected. Verify the complete address independently. No amount or fee is taken from the QR.

Manage → Security settings → Biometric settings offers separate account-specific unlock and send options, off by default. Each wraps the vault secret with a separate Android Keystore AES-GCM key requiring strong biometric authentication per use. Any enrolled strong biometric may qualify. Only enable on a personal device. When enabled, the single send button requires biometrics after review in both modes, without another password prompt, for any amount permitted by your transfer rules. Use a cap and allowlist. Keep a private key backup. Changing it disables both options. If enrollment changes, use your usual login and disable then enable each option again.

</details>

<details>
<summary>Earlier interface previews · Beta 0.10</summary>

![Wallet, Send and Review in dark mode](docs/Wart-0.10-dark.png)

[Light mode preview](docs/Wart-0.10-light.png) · These are layout previews with sample data. Actual screens vary by device.

</details>

## Local builds

JDK 17 at tools/jdk/Contents/Home, Android SDK 35 android.jar at tools/android-35/android.jar and Google build tools 35 at tools/android-15/ (adjust env.sh and build.sh for local paths). Run bash dependencies.sh then bash build.sh. Build in a clean directory. The first build generates a private development signing identity in private/. Keep that directory out of version control. A fresh signing identity cannot update an existing install.

Run all offline regressions with `bash test/run-offline.sh`.

Offline JVM checks

```bash
source env.sh
mkdir -p build/live
javac --release 11 -cp "$CP:tools/json.jar" -d build/live src/{Core,Network,Scan,BalanceLoop,AccountSave,AmountEdit}.java test/*.java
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
