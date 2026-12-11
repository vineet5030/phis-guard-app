# Phase 15: release, download page and demo-day material

1. Build the signed APK: `scripts\make_release.bat` (in the app folder). Back up `phishguard-release.jks` and `keystore.properties`.
2. `publish_page.bat` copies the APK into `download-page\` and writes its SHA-256 into the page.
3. Host `download-page\` (Firebase Hosting, GitHub Pages) or open `index.html` locally.

Also here: `DEMO_DAY_CHECKLIST.md`, `SLIDES_OUTLINE.md` (5 slides), `ARCHITECTURE_ONE_PAGE.md`,
`INCOMPLETE.md`. Likely judge questions with answers are in `docs/PRESENTATION_GUIDE.md` (section 7).
