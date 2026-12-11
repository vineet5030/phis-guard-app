# Phase 12: multi-hour test plan (3–4 phones)

## Phones
Use 3–4 phones from different makers (for example vivo, Samsung, Xiaomi/Redmi, Realme/OnePlus), Android 10+.
On each: install the same signed APK, finish onboarding (call-screening role, contacts, SMS, notification
access, battery optimisation OFF, autostart ON for vivo/Xiaomi/Realme), and load the demo lists.
A second phone (or two SIMs) is needed to make calls. Record the phone model and Android version.

## Every 20–30 minutes, repeat all demo scenarios
| # | Scenario | Expected |
|---|---|---|
| 1 | Call from a blocklisted number | Rejected, stage Block list |
| 2 | Call from a saved contact | Rings, stage Saved contact |
| 3 | Call from an unknown normal number | Rings, stage AI number model, score < 50% |
| 4 | Call twice within 10 min from the same unknown number | Second call warns (repeat caller) |
| 5 | SMS: KYC/UPI phishing sample | Warning notification with reason |
| 6 | SMS: Hindi phishing sample | Warning |
| 7 | SMS: OTP / delivery / personal | No warning |
| 8 | WhatsApp message (from the second phone): "lucky draw… fee bhejein" | Warning from notification text |
| 9 | Settings › Demo mode › Run demo | 12/12 calls, 13/13 messages |
| 10 | Settings › Call check speed | Average under 10 ms |

## Measure each round
Correct (yes/no per scenario), decision time (from Logs / Call check speed), battery % (note it every
hour), whether the service is still the call-screening app, and any crash (adb logcat -b crash).

## Break it on purpose (once per phone, then rerun scenarios 1–3 and 5)
Airplane mode on · backend stopped · 5 calls in 2 minutes · phone restart · a contact added and
removed while the app is closed · battery saver on · app swiped away from recents · low storage.

## Pass rule
No missed decisions, no service deaths, no crashes, average decision under 10 ms on every phone,
battery drain from PhishGuard under 2% per hour (Settings › Battery › app usage).

Fill `results_template.csv` (one row per scenario per round). `summarise.py` turns it into the results table.
