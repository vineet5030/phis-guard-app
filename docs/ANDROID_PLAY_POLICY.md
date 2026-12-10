# Android & Google Play: what PhishGuard may use

Checked on 10 Dec 2026 against Google Play's policy pages:
- [Use of SMS or Call Log permission groups](https://support.google.com/googleplay/android-developer/answer/10208820)
- [Permissions used only in default handlers](https://developer.android.com/guide/topics/permissions/default-handlers)

| Feature | How it works | Needs | Google Play |
|---|---|---|---|
| Call screening | `CallScreeningService` + the **Caller ID & spam app** role (`ROLE_CALL_SCREENING`) | User picks PhishGuard as Caller ID & spam app | Allowed. No Call Log permission is used. Android gives the service about 5 s per call. |
| SMS scam warning | `SMS_RECEIVED` broadcast (`RECEIVE_SMS`) | RECEIVE_SMS permission | **Restricted.** Only allowed for the default SMS app or an approved exception. "Caller ID, spam detection, and/or spam blocking" covers RECEIVE_SMS/READ_SMS. You must file the **Permissions Declaration Form** in Play Console, and Google reviews it. |
| Hide / delete scam SMS | Not built | Default SMS app role | Would need PhishGuard to be a full SMS app. |
| Email + chat links | `NotificationListenerService` | Notification access (user turns it on) | Allowed with a clear in-app explanation (Prominent disclosure). |
| QR from picture | Photo picker + ZXing on the device | Nothing | Allowed. |

**For the competition (APK installed directly)** everything above works as it is; the Play
restrictions only apply when publishing on Google Play.

**Before publishing on Play:** fill the Permissions Declaration Form for RECEIVE_SMS (or drop SMS
reading and rely on notification access), add a privacy policy URL, and complete the Data safety
form ("data is processed on device, not collected").
