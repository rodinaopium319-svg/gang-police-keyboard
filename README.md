# GaNg PoLiCe keyboard

Arabic keyboard (IME) with a shortcuts app, in one small APK. No libraries, no Gradle.

- Layouts: ترتيب السراب (default) and ترتيب كيبورد الفون
- Pages: Arabic, English, 123. Long-press on ا gives آ أ إ ء ٱ
- Shortcuts: one or more letters, expand on space, export/import
- Settings: height, width, key size, font size
- Keys commit on finger-down, one pointer per finger

Build: `./build.sh` (needs JDK 17 and the Android SDK). GitHub Actions builds on every push and publishes the APK under Releases.
