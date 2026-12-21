# Nexora Widgets
Native Android home-screen widgets, Arabic UI. Android 8+. No account required.
Build with GitHub Actions. Public releases contain the signed NexoraWidgets.apk. Configure repository secrets WIDGETS_KEYSTORE_BASE64 and WIDGETS_KEY_PASSWORD first, then run Android release from Actions. Keep the same signing key for all releases, increment versionCode and versionName, and publish using the workflow. Never commit the signing key. Unsigned validation builds cannot be installed. Device testing is still required.

## v1.1 Studio collection
16 themes, 4 widget layouts, 8 font options including Cairo, Noto Kufi Arabic and Noto Naskh Arabic. Font files and OFL licenses are fetched from a pinned Google Fonts revision by `bash scripts/prepare-fonts.sh` before building. Run this script before building locally. Existing settings and application ID remain unchanged.
