# Nexora Widgets
Native Android home-screen widgets, Arabic UI. Android 8+. No account required.
Build with GitHub Actions. Public releases contain the signed NexoraWidgets.apk. Configure repository secrets WIDGETS_KEYSTORE_BASE64 and WIDGETS_KEY_PASSWORD first, then run Android release from Actions. Keep the same signing key for all releases, increment versionCode and versionName, and publish using the workflow. Never commit the signing key. Unsigned validation builds cannot be installed. Device testing is still required.

## v1.1 Studio collection
16 themes, 4 widget layouts, 8 font options including Cairo, Noto Kufi Arabic and Noto Naskh Arabic. Font files and OFL licenses are fetched from a pinned Google Fonts revision by `bash scripts/prepare-fonts.sh` before building. Run this script before building locally. Existing settings and application ID remain unchanged.

## 2.0.0 — Nexora Download
The main interface is now a native downloader for permitted public individual YouTube, Instagram and TikTok videos. It discovers available resolutions, downloads the selected format, merges audio/video with FFmpeg, and saves into Downloads/Nexora on Android 10+. It also supports share-to-app, audio-only M4A, local history, and cancellation. Existing widgets and the signed update path remain available in Settings. The release asset name and applicationId deliberately remain unchanged for existing installations. ARM64 only for this build. Downloads run in the app process; background completion after process death is not guaranteed. No cookies, account login, private media or DRM bypass. Site support varies.

### Third-party source and distribution
The downloader includes GPL-3.0 youtubedl-android/FFmpeg AARs: https://github.com/yausername/youtubedl-android/tree/0.18.1 . Upstream build scripts and source are at that revision; yt-dlp source: https://github.com/yt-dlp/yt-dlp ; FFmpeg source: https://ffmpeg.org/download.html . The new download components require GPL-compatible distribution. Review upstream license obligations before redistributing binaries beyond personal testing.

## Optional YouTube session (2.0.5)
Users may explicitly choose their own Netscape-format cookie file from Android's document picker. Only unexpired youtube.com-domain rows are imported; saved state is encrypted with Android Keystore AES-GCM in private no-backup storage. A short-lived private plaintext file is passed to yt-dlp for YouTube requests, then removed; request remnants are cleaned on initialization. No cookie values are included in app diagnostics or GitHub releases. Delete the session in Settings. Authentication does not guarantee access, age verification, or download permission. Do not share session files or use another person's credentials.

## Official Google account chooser (2.0.6)
The optional Google account screen uses Android Credential Manager and Google Identity. Configure a Google Cloud project, consent screen/test users if required, an Android OAuth client for package com.nexora.widgets with the installed APK's signing SHA-1 shown in the app, and a Web OAuth client ID from that same project. Enter only the public Web client ID in Settings. No client secret is used. Profile selection is in-memory only; no ID token is persisted, sent to yt-dlp, or accepted as a backend session. No server-side authentication is implemented. This feature does not confer YouTube video access/download permissions. The pre-existing local session import remains independent.

## 2.0.7 — Preconfigured Google account chooser
The user-provided public OAuth client ID is built into GoogleAccountActivity. It must be a Web application OAuth client in the same project as the Android client for the installed package and signing certificate. End users no longer enter client IDs. Developer diagnostics show the package and SHA-1. Public availability is subject to Google's audience, publishing and verification settings; no client secret is embedded. Account choice still does not create a backend session or grant YouTube download permissions.
