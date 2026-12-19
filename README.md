# SafeDNS (https_dns_proxy_rust)

![Version](https://img.shields.io/badge/version-0.6.4-blue)
![License](https://img.shields.io/badge/license-GPL--3.0--or--later-green)
![Platform](https://img.shields.io/badge/platform-Android%207.0%2B%20(arm64--v8a)-brightgreen)
![Rust](https://img.shields.io/badge/rust-2024%20edition-orange)

SafeDNS is a lightweight, asynchronous DNS-over-HTTPS (DoH) proxy written in Rust, packaged as a modern Android app. It encrypts all DNS lookups on your device, without root, so your ISP and local network can no longer read or tamper with them.

The core is a memory-safe Rust implementation of the original C-based [https-dns-proxy](https://github.com/aarond10/https_dns_proxy), fully compliant with [RFC 8484](https://datatracker.ietf.org/doc/html/rfc8484). It runs inside the app as a native library (`libhttps_dns_proxy_rust.so`) and is controlled from a Jetpack Compose UI through JNI.

## 📑 Table of Contents

- [How It Works](#-how-it-works)
- [Features](#-features)
- [Supported DNS Providers](#-supported-dns-providers)
- [Requirements](#-requirements)
- [Building from Source](#-building-from-source)
- [Continuous Integration](#-continuous-integration)
- [Project Structure](#-project-structure)
- [Tech Stack](#-tech-stack)
- [Documentation](#-documentation)
- [License & Credits](#-license--credits)

## Screenshots (Dark theme)

<br/>
<p align="center">
  <img src="screenshots/ss1.png" width="150" />
  <img src="screenshots/ss2.png" width="150" />
  <img src="screenshots/ss3.png" width="150" />
  <img src="screenshots/ss4.png" width="150" />
  <img src="screenshots/ss5.png" width="150" />
</p>
<br/>


## 🔍 How It Works

```
 Apps ──▶ Android resolver ──▶ VpnService (virtual DNS 10.0.0.2 / fd00::2)
                                        │
                                        ▼
                        SafeDNS Rust core (127.0.0.1:5053)
                  ┌─────────────────────┼─────────────────────┐
                  ▼                     ▼                     ▼
             DNS cache          In-flight dedup       DoH client (HTTP/2)
                                                              │
                                                              ▼
                                              Your DoH provider (HTTPS)
```

1. SafeDNS starts an Android `VpnService` that routes **only** a virtual DNS address through the tunnel. All other traffic bypasses the VPN, so your normal connection speed and stability are unaffected.
2. DNS packets (IPv4 and IPv6) are intercepted and handed to the local Rust proxy, which listens on port `5053` over UDP and TCP. This avoids Android's restriction on binding privileged ports such as `53`.
3. The proxy answers from its cache when it can. Otherwise it forwards the query to your chosen DoH resolver over a persistent, pooled HTTPS connection and returns the response to the app.

## ✨ Features

### Privacy & Security
- **Encrypted DNS:** Every query is sent over HTTPS (RFC 8484), protecting it from snooping and tampering.
- **No root required:** Works entirely through Android's `VpnService` API.
- **Native TLS verification:** Uses the Android system trust store through `rustls-platform-verifier`.
- **Local-only logging:** Query logs stay on your device and can be paused, copied, cleared, or exported to a file.
- **Self-exclusion:** The app always excludes itself from the tunnel to prevent DNS loops.

### Performance
- **Sharded DNS cache:** 16 independent buckets keep lock contention low under heavy concurrent load. Entries use the TTL returned by the DoH server (clamped to 1–3600 seconds), falling back to your configured cache TTL when a response carries none.
- **In-flight deduplication:** Simultaneous identical queries, such as the classic A + AAAA burst, trigger a single upstream request. Every waiter receives the same result.
- **Persistent connections:** One shared HTTP client with a connection pool (up to 32 idle connections per host, TCP keep-alive, `TCP_NODELAY`) avoids repeated TLS handshakes.
- **Automatic retries:** Failed DoH requests are retried (up to 3 attempts) with a short backoff to ride out transient network errors.
- **Cache-friendly responses:** TTLs in responses returned to Android are set to 0, so the system resolver always asks SafeDNS and lets the proxy cache do the work.
- **Bootstrap resolution:** The provider's hostname is resolved through configurable bootstrap DNS servers and refreshed periodically, with an IPv4 fallback.
- **Optional HTTP/3 (QUIC):** Experimental, see [Building from Source](#-building-from-source).

### App & Usability
- **One-tap connection:** A merged status and power button for instant protection.
- **Premium UI:** A compact dashboard with animated status feedback, built with Jetpack Compose and Material 3.
- **Themes:** System, Light, Dark, and pure-black AMOLED.
- **Per-app control:** Choose which apps are excluded from DNS interception.
- **IPv6 support:** Intercepts IPv6 DNS traffic with correct UDP checksum handling.
- **Live metrics:** Real-time latency tracking with a configurable heartbeat ("Latency Pulse") interval and ping domain.
- **Traffic statistics:** UDP, TCP, and malformed query counters, plus manual cache clearing.
- **Activity log:** Chronological query log with status and latency per request.
- **Quick Settings tile:** Toggle protection from the notification shade.
- **Auto-start:** Resume protection automatically after a reboot.
- **Update checker:** Checks GitHub for newer releases from within the About dialog.

## 🌐 Supported DNS Providers

| Provider | DoH Endpoint | Bootstrap IP |
|----------|--------------|--------------|
| Cloudflare | `https://cloudflare-dns.com/dns-query` | 1.1.1.1 |
| Google | `https://dns.google/dns-query` | 8.8.8.8 |
| AdGuard | `https://dns.adguard-dns.com/dns-query` | 94.140.14.14 |
| Quad9 | `https://dns.quad9.net/dns-query` | 9.9.9.9 |
| Mullvad | `https://base.dns.mullvad.net/dns-query` | 194.242.2.2 |
| Custom | Any RFC 8484-compliant URL | Your choice |

## 📋 Requirements

**To run the app**
- Android 7.0 (API 24) or newer
- An `arm64-v8a` device

**To build from source**
- Rust (stable, 2024 edition) with the `aarch64-linux-android` target
- [`cargo-ndk`](https://github.com/bbqsrc/cargo-ndk) and the Android NDK (r29 is used in CI)
- JDK 21
- Android SDK (compile/target SDK 37)

## 🔧 Building from Source

### 1. Build the native Rust library

The helper script installs missing prerequisites (the Rust target and `cargo-ndk`), cross-compiles the core for `arm64-v8a`, and copies the resulting `.so` into the Android project's `jniLibs` directory:

```bash
./build_android.sh
```

> The script also keeps the `Cargo.toml` version in sync with `versionName` in `android/app/build.gradle`.

To build the library manually:

```bash
rustup target add aarch64-linux-android
cargo ndk --target aarch64-linux-android --platform 26 build --release --lib --features jni
```

### 2. Build the Android app

```bash
cd android
./gradlew assembleDebug     # build a debug APK
./gradlew installDebug      # build and install on a connected device
```

### Optional features

| Cargo feature | Purpose |
|---------------|---------|
| `jni` | Android JNI bridge, Android logging, and native certificate verification (enabled by `build_android.sh`) |
| `http3` | Opt-in HTTP/3 (QUIC). Increases binary size and requires `--cfg reqwest_unstable` (already set in `.cargo/config.toml`) |

Pass extra features to the build script with `EXTRA_FEATURES`, for example:

```bash
EXTRA_FEATURES=http3 ./build_android.sh
```

### Release builds

Signed release APKs are produced by the **Release Build** GitHub Actions workflow. Signing is configured through the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` repository secrets. Local builds without these variables simply skip signing.

## 🤖 Continuous Integration

| Workflow | Trigger | Description |
|----------|---------|-------------|
| **Android CI** | Manual (`workflow_dispatch`) | Builds the Rust core and a debug APK, then uploads it as an artifact |
| **Release Build** | Manual (`workflow_dispatch`) | Builds a signed release APK and publishes a GitHub Release tagged `v<version>` with generated release notes |
| **Security Audit** | Push (Rust sources / manifests), weekly (Mondays 06:00 UTC), or manual | Runs `cargo audit` against the dependency tree |

Dependabot keeps GitHub Actions and Cargo dependencies up to date.

## 🗂 Project Structure

```
.
├── src/
│   └── lib.rs                  # Rust core: DoH proxy, cache, dedup, JNI bindings
├── android/                    # Android Studio / Gradle project
│   └── app/src/main/java/io/github/SafeDNS/
│       ├── MainActivity.kt     # Entry point, settings, DNS profiles
│       ├── ProxyService.kt     # VpnService + native proxy lifecycle
│       ├── ProxyTileService.kt # Quick Settings tile
│       ├── BootReceiver.kt     # Auto-start on boot
│       └── ui/                 # Compose screens, components, theme
├── build_android.sh            # Cross-compile the Rust core for Android
├── ANDROID.md                  # Android integration guide
├── GEMINI.md                   # Project notes and recent changes
└── .github/workflows/          # Android CI, release, and security audit
```

## 🧱 Tech Stack

- **Core:** Rust (2024 edition), [Tokio](https://tokio.rs), [reqwest](https://github.com/seanmonstar/reqwest) (rustls, HTTP/2), [hickory-resolver](https://github.com/hickory-dns/hickory-dns), `socket2`
- **Android:** Kotlin, Jetpack Compose (Material 3), `VpnService`
- **Bridge:** JNI (`jni` crate), `android_logger`
- **Security:** `rustls`, `rustls-platform-verifier`, weekly `cargo audit`

## 📚 Documentation

- [ANDROID.md](ANDROID.md): integrating the Rust library into an Android app, including the JNI package-name note.
- [GEMINI.md](GEMINI.md): project overview, implementation notes, and recent changes.

## 📄 License & Credits

Licensed under the [GNU General Public License v3.0 or later](LICENSE).

Created by **sms1sis**. Project repo: [https_dns_proxy_rust](https://github.com/sms1sis/https_dns_proxy_rust/tree/android-app)
