# Roadmap

## Current baseline

The current release is **v1.1.7**.

ZQMP now has guest browsing, QR login, recommendations, liked songs, search, playlist details, similar songs, an editable queue, lyrics, Media3 controls, adaptive phone and tablet layouts, and encrypted token storage.

A few rules should stay in place as the project grows:

- Only play what the signed-in account is allowed to play.
- Do not bypass memberships, purchases, region limits, or DRM.
- Keep QQ sessions on the server and encrypt the app token on the phone.
- Do not add ads, analytics, or unnecessary data collection.
- Check Android behavior at runtime instead of assuming a new API exists.
- Keep delivery folders limited to the latest APK, source archive, package, and checksums.

## Next focus

The next versions should improve the existing flow before adding more features:

1. Fewer playback and login edge cases.
2. More consistent behavior on phones, tablets, landscape screens, and small windows.
3. Better lyrics and queue interactions.
4. A repeatable release checklist.

## P0: Stability and regression coverage

The goal is to make playback, login, and logout dependable.

- Test network changes, audio focus loss, unplugged headphones, Bluetooth disconnects, and incoming calls.
- Test expired tokens, server restarts, leaving login halfway through, repeated login taps, and logging in again after logout.
- Check queue restore after a cold start or process death, including Media3 service recreation.
- Give playback failures useful categories: no permission, expired URL, network failure, or server unavailable.
- Keep a test matrix for Android 12, 14, 16, and 17 across portrait, landscape, tablet, split-screen, and freeform windows.

**Done when:** core automated tests pass, interrupted playback either recovers or fails clearly, and an expired session can be replaced without clearing app data.

## P1: Playback details

The goal is to make common actions feel quicker and clearer.

- Add a “jump to current song” action, drag sorting, swipe removal, and a clear confirmation before clearing the queue.
- Improve cover loading, long song and artist names, large font settings, and very short windows.
- Handle no-lyrics and instrumental tracks, keep lyric scrolling stable, and restore following after the user seeks in lyrics.
- Evaluate playback speed and sleep timer only after there is a clear need for them.
- Check lock-screen and notification metadata, artwork, playback state, and queue updates.

**Done when:** common player sizes need no scrolling, artwork is not cropped in landscape, lyrics follow and seek correctly, and queue mistakes can be avoided or undone.

## P1: Visual consistency

The goal is to give ZQMP a small, repeatable design system.

- Consolidate corner radii, spacing, shadows, text sizes, and icon sizes into shared tokens.
- Use the same title, empty, loading, error, and retry patterns across screens.
- Recheck the relationship between the navigation bar, mini player, and full-screen player.
- Keep settings ordered around account, appearance, playback, notifications, data, and about.
- Review dark mode, disabled dynamic color, contrast, and large accessibility text.

**Done when:** similar controls use the same sizing and spacing, settings keep primary actions easy to find, and all three themes remain readable.

## P2: Account and server setup

The goal is to make self-hosting and connection problems easier to diagnose.

- Show connection progress and separate address, token, permission, and network failures.
- Add server version information to the health check and warn about client/server mismatches.
- Define clear behavior for token revocation, session expiry, and multiple devices.
- Expand the Debian and Docker Compose notes to include backup and upgrade steps.
- Review TCP tunnel reconnects and server switching without exposing credentials.

**Done when:** most connection problems can be fixed from the app hint, upgrades preserve encrypted credentials where possible, and logs stay redacted.

## P2: Tablets and large screens

The goal is to use tablet space instead of stretching the phone layout.

- Tune the sidebar and content widths and review long-list performance.
- Try a two-column landscape view with a list on one side and details or queue on the other.
- Check keyboard, mouse, and trackpad use.
- Keep focus order and content descriptions stable.

**Done when:** tablet portrait and landscape layouts avoid empty space and overflow, and the main navigation works with a keyboard.

## P3: Ideas to evaluate

These need a technical check against the upstream API, account permissions, and licensing before implementation:

- Downloads and offline playback, with clear storage and copyright rules. Audio should not be cached by default.
- Playlist creation and editing, including rollback when a write fails.
- Translated or romanized lyrics, after checking source stability and caching cost.
- Home screen widgets, after checking Media3 binding and Android version differences.
- Equalizer or audio effects, after checking system APIs and device support.

## Suggested order

1. **v1.1.7** — mini player alignment, adaptive player layout, and settings cleanup.
2. **v1.1.8** — fixes from real-device feedback, especially small windows and large text.
3. **v1.2.0** — playback recovery, audio focus, queue actions, and lyric following.
4. **v1.3.0** — settings structure, tablet layouts, and connection diagnostics.
5. Later versions — choose offline, widget, or lyric extras based on actual use.

## Release checklist

- Unit tests, instrumentation tests, Release Lint, and the Release build pass.
- Check guest mode, QR login, play, pause, previous, next, seeking, repeat modes, likes, and logout on a device or emulator.
- Check portrait, landscape, tablet, and system insets. No player scrolling, cropped artwork, or hidden controls.
- Check that a cold start does not auto-play, playback survives closing the player screen, and notification state matches the media session.
- Review source and logs for tokens, cookies, server keys, and playback URLs.
- Verify APK version, signature, and SHA-256, then remove older delivery files.
