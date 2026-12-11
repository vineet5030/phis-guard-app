# Demo-day checklist (PhishGuard AI)

## The night before
- [ ] All demo phones charged to 100%; chargers and a power bank packed.
- [ ] Signed APK on a **USB stick** and in Google Drive, with its SHA-256 written down.
- [ ] **Backup screen recording** (2–3 min) of the full demo on the phone, saved on the laptop AND the USB stick.
- [ ] Presentation guide read; 5 slides ready (`SLIDES_OUTLINE.md`).
- [ ] Laptop: dashboard built (`npm run build`) so it runs without internet in demo mode.

## One hour before
- [ ] Each phone: PhishGuard is the **call-screening app** (Settings › Apps › Default apps › Caller ID & spam).
- [ ] Permissions green on PhishGuard's Protection status: contacts, SMS, notifications, call screening.
- [ ] Battery optimisation OFF for PhishGuard; autostart ON (vivo/Xiaomi/Realme).
- [ ] Demo numbers ready: one blocked number, one saved contact, one unknown number on the second phone.
- [ ] Settings › Demo mode › Run demo: shows 12/12 calls and 13/13 messages.
- [ ] Settings › Call check speed: run the speed test once (shows < 10 ms).
- [ ] Backend (if used): `uvicorn app.main:app` running and `/health` OK. If not, the app still works offline: say so.
- [ ] Do Not Disturb ON for other apps so notifications don't interrupt; volume up for the warning sound.

## If something fails
- No signal / no internet: everything on the phone works offline. Show Demo mode and Quick Scan.
- A call doesn't connect: use Demo mode (same pipeline, shows stage and time) and the Logs of earlier calls.
- Phone dies or app crashes: play the backup recording, then reinstall from the USB stick (`adb install -r`).
- Dashboard has no internet: it switches to labelled demo data automatically.

## Can someone else follow this?
Hand this sheet to a teammate the day before and let them run it once without help.
