# Privacy Policy for LiftIQ

**Effective Date:** December 29, 2026

LiftIQ (`com.healthapp.liftiq`) is designed as an offline-first, privacy-focused strength training and recovery companion. This Privacy Policy explains what data LiftIQ accesses, how that data is processed and stored, and how you can manage or delete it.

---

## 1. Local-Only Data Storage

All workout logs, exercise definitions, sets, reps, weights, routines, and manual recovery overrides you create in LiftIQ are stored **locally on your device** using an on-device Room SQLite database (`liftiq.db`) and local app preferences (`liftiq_recovery_prefs`).

- LiftIQ operates **no backend servers** and requires **no user account**.
- LiftIQ does **not** include third-party advertising SDKs, analytics trackers, or data brokers.
- Your workout and health data is never transmitted to LiftIQ servers.

---

## 2. Health Connect Data & Permissions

If you choose to connect LiftIQ to Android Health Connect, LiftIQ requests only the permissions required for its core recovery and workout logging features:

- **`READ_WEIGHT`** — Reads recent body weight measurements to display body-weight context alongside your strength training history.
- **`READ_SLEEP`** — Reads recent sleep session durations to compute your daily readiness and recovery score.
- **`READ_RESTING_HEART_RATE`** — Reads recent resting heart rate measurements to evaluate cardiovascular recovery against your baseline.
- **`WRITE_EXERCISE`** — Writes completed strength-training workout sessions from LiftIQ to Health Connect when you log workouts.

### Health Connect Limited Use Compliance
Information received from Health Connect is used strictly to provide and improve user-facing fitness and recovery features within LiftIQ on your device, in accordance with the [Google Health Connect Permissions Policy](https://support.google.com/googleplay/android-developer/answer/9888170) (including Limited Use requirements). LiftIQ **never** sells Health Connect data, uses it for advertising, shares it with third parties, or uploads it to external servers.

---

## 3. On-Device AI Coaching (Gemini Nano)

LiftIQ offers optional on-device training recommendations powered by **Google ML Kit GenAI Prompt (Gemini Nano)**:

- Coaching prompts—including recent workout sets and recovery summaries—are processed **locally on your device**.
- No workout or health prompt data is sent to LiftIQ servers.
- Note that Google ML Kit and Google Play Services may collect standard anonymized diagnostic telemetry (such as model download status, feature availability, and API performance/error metrics) subject to Google's Privacy Policy.

---

## 4. Manual Backups & Device Transfers

- **Manual JSON Export / Import:** You may manually export your LiftIQ workout history, routines, custom exercises, and recovery overrides as a JSON file (`liftiq-backup`) to a storage location of your choosing. Exported JSON files are **unencrypted**; you are responsible for securing any exported backup files.
- **Cloud Backup Excluded:** LiftIQ explicitly excludes `liftiq.db` and `liftiq_recovery_prefs.xml` from Android cloud backups (`data_extraction_rules.xml` and `backup_rules.xml`), so your health and workout database is not silently uploaded to cloud backup services.
- **Device-to-Device Transfer:** On Android 12 and newer, LiftIQ permits encrypted local phone-to-phone device transfers (`device-transfer`) so your training history can migrate when you set up a new device.

---

## 5. Data Retention & Deletion

You remain in full control of your data at all times:

- **Delete App Data:** You can permanently delete all locally stored LiftIQ workouts, routines, and preferences at any time by going to **Android Settings > Apps > LiftIQ > Storage & cache > Clear storage**, or by **uninstalling** LiftIQ.
- **Revoke Health Connect Access:** You can revoke any or all Health Connect permissions at any time in **Android Settings > Health Connect > App permissions > LiftIQ**, and you can manage or delete exercise sessions previously written by LiftIQ directly within Health Connect.

---

## 6. Contact

If you have questions about this Privacy Policy or LiftIQ's privacy practices, contact:

- **Email:** `avneeshgopro@gmail.com`
