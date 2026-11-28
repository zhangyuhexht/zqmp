# ZQMP

**ZQMP** stands for **ZYH QQ Music Player**. It is a personal Android client I built for my own QQ Music account, with a small self-hosted backend for login and playback requests.

The phone app never stores QQ cookies. QR login and the QQ session stay on the server; the phone only keeps an encrypted app token. The app can also be opened as a guest, but playback and account sync need a login.

This project is not affiliated with Tencent or QQ Music. It only plays content the signed-in account is allowed to play. There is no VIP bypass, DRM workaround, or region bypass.

## Features

- Kotlin, Jetpack Compose, and Material 3 / Material You.
- Phone, small tablet, and large tablet layouts based on the available width.
- Daily recommendations, personal recommendations, recommended playlists, liked songs, search, playlist details, and similar songs.
- Guest browsing without saving a login on the device.
- QQ Music QR login, with QQ and WeChat as alternate channels when the server supports them.
- Media3 playback, notification controls, queue editing, repeat, repeat-one, and shuffle.
- A full-screen player with lyrics, landscape layout, and adaptive sizing for short screens.
- 320 kbps by default, falling back to 128 kbps when 320 kbps is unavailable.
- Android Keystore AES/GCM protection for the app token.
- No analytics, ads, or audio downloads.

The current app UI is in Simplified Chinese.

## Screenshots

| Player | Mini player |
| --- | --- |
| ![Portrait player](docs/screenshots/player-portrait.png) | ![Mini player](docs/screenshots/mini-player.png) |

## How it works

```text
Android app  --HTTPS + app token-->  Node.js BFF  --HTTP-->  pinned QQ Music API
     |                                    |
     |                                    +-- QQ login session and server state
     +-- encrypted token in Android Keystore
```

The BFF is the only service exposed outside the server. The upstream API listens on loopback locally or stays inside the Docker network.

The Android app pins the public key of the server certificate bundled in the app. If you generate a new certificate, copy it to `android/app/src/main/res/raw/zqmp_server_crt` and rebuild the APK.

## Build the Android app

You need JDK 21 and Android SDK 37.1. The Gradle wrapper is included.

```bash
cd android
./gradlew assembleRelease
```

On Windows, use `gradlew.bat` instead. The APK is written to:

```text
android/app/build/outputs/apk/release/app-release.apk
```

The release build currently uses the debug signing configuration for personal sideloading. It is not signed for Play Store distribution.

```bash
adb install -r android/app/build/outputs/apk/release/app-release.apk
```

## Run the backend

### Docker Compose

Requirements: Node.js 24 or newer, OpenSSL, and Docker with Compose.

```bash
cd backend
node init.mjs
cp .env.example .env
```

Put the value from `state/repo-session-secret.txt` into `QQ_SESSION_SECRET` in `.env`.

Before building the app, copy the generated certificate into the Android project:

```bash
cp tls/server.crt ../android/app/src/main/res/raw/zqmp_server_crt
```

Then start the services:

```bash
docker compose up -d --build
docker compose logs -f
```

Health check:

```bash
curl -k https://127.0.0.1:3201/api/health
```

Keep `state/` and `tls/` persistent. Do not commit them. Replacing `tls/server.crt` or `tls/server.key` without updating the certificate in the Android app will break the pinned connection.

### Windows LAN setup

Install the pinned backend package, generate the local files, and start the two local processes:

```powershell
cd backend\repo1
npm install
cd ..
node init.mjs
copy .env.example .env
start-local.cmd
```

Fill in `QQ_SESSION_SECRET` in `.env` before starting. Keep the minimized server window open.

On the phone, enter:

```text
https://YOUR_COMPUTER_LAN_IP:3201
```

Use the value from `state/app-token.txt` as the access token. Android 16 and 17 may ask for local network access before the app can connect.

The local Repo 1 process listens on `127.0.0.1:3200`. The BFF listens on HTTPS port `3201`. If Windows Firewall blocks the phone, `configure-firewall.ps1` opens `3201` for the local network only.

### Remote access

For a TCP tunnel, forward the remote port to local port `3201` and use:

```text
https://YOUR_TUNNEL_HOST:REMOTE_PORT
```

Use a TCP tunnel rather than an HTTP/HTTPS website tunnel that adds a browser verification redirect. The BFF terminates TLS itself, so the tunnel does not need another certificate.

## Login

1. Open ZQMP. Guest mode works without a server.
2. Open **My** or **Settings** and choose **Login to QQ Music**.
3. Enter the server address and app token.
4. Pick QQ Music, QQ, or WeChat.
5. Scan the QR code and confirm on the phone.

The app token is saved only after the server confirms the QQ login. Failed connections do not save it.

## Tests

```bash
cd android
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
./gradlew lintRelease
```

The instrumentation tests need a connected Android device or emulator.

Backend smoke test, with the server running:

```bash
cd backend
NODE_TLS_REJECT_UNAUTHORIZED=0 node smoke-test.mjs
```

The smoke test covers health, token rejection, login channels, search, VIP status, lyrics, and HTTPS playback. Account-dependent checks run only when the backend already has a QQ session.

## Privacy and limits

- QQ sessions and cookies stay on the server.
- The app token is encrypted with Android Keystore before it is stored.
- Logs do not include tokens, cookies, playback URLs, or full query strings.
- Metadata and lyrics may be cached for offline viewing. Audio is not cached for offline playback.
- Android-specific behavior is checked at runtime, with fallbacks for older versions.
- The APK attached to the first release is the personal build and pins the certificate used by that deployment. To use a different backend certificate, replace the bundled PEM and build your own APK.
- The upstream QQ Music API is unofficial and intended here for personal, non-commercial use.

## Roadmap

See [ROADMAP.md](ROADMAP.md) for the next stability, playback, UI, and backend work.
