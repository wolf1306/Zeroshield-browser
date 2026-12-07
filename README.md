# ZeroShield Browser

A small, quiet, privacy-first browser for Android — phones, tablets, and Android TV.
Built on the system WebView (the engine already on the device), so it stays light:
no account, no telemetry, no sponsored anything.

## Features

- **Serious blocking, on by default** — a 275,000+ domain blocklist (ads, trackers,
  miners, malvertising), host-pattern rules, ad-network URL rules, an aggressive mode
  against fingerprinters and data brokers, and cosmetic hiding including YouTube ad
  handling. A shield counter in the address bar shows what was stopped.
- **Tracking-parameter stripping** — `utm_*`, `fbclid`, `gclid` and friends are removed
  from addresses before pages load.
- **Spaces & tabs** — Personal / Work / Watch spaces, up to 8 tabs each, with
  **sleeping tabs** (background pages pause) and tab restore on launch
  (URLs only — cookies are still wiped on exit).
- **Hide anything** — tap any element on a page and it stays hidden on that site.
- **Reading mode** — one tap turns an article page into clean, quiet text.
- **Private tabs** — marked 🔒; their session data is wiped when they close.
- **Per-site zoom**, remembered. **Find on page.** **Reopen closed tab.**
- **On-device history & bookmarks** — stored only on the phone, clearable any time.
- **Customization** — 9 themes, 6 start-page "walls", 3 bar sizes, 4 search engines
  (DuckDuckGo default), address-bar commands (`zs history`, `zs read`, `zs zap`, …).
- **Hardened defaults** — HTTPS-only with automatic upgrades, third-party cookies off,
  no file/content access, Safe Browsing on, pop-up and adware-redirect blocking,
  one-tap session wipe, and it can be set as the system default browser.

## Build

Requires JDK 17 and Android SDK 35.

```sh
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`.

### Signing (optional)

Release signing is read from the environment so no credentials live in the repo:

```sh
export ZEROSHIELD_KEYSTORE=/path/to/keystore.jks
export ZEROSHIELD_STORE_PASSWORD=…
export ZEROSHIELD_KEY_ALIAS=…
export ZEROSHIELD_KEY_PASSWORD=…
./gradlew assembleRelease
```

Without those variables, builds use the standard Android debug key.

## Notes

- The blocklist in `app/src/main/assets/blocklist.txt` is a merged public list
  (StevenBlack-style hosts format). YouTube and other major service domains are
  deliberately not on it.
- Some sites serve ads from the same servers as their content; no blocker can
  promise zero ads everywhere. ZeroShield attacks them at the network, cosmetic,
  and player level.

## License

MIT — see [LICENSE](LICENSE).
