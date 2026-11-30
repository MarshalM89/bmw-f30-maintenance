<p align="center">
  <img src="docs/screenshots/icon.png" width="300" alt="App icon">
</p>

<h1 align="center">BMW Maintenance</h1>

<p align="center">
  An Android maintenance log for a 2014 BMW 320d (F30, N47 diesel, ZF 8-speed automatic).<br>
  Distance-based service reminders, fuel tracking, tyres, documents, photos and a model-specific advice guide.
</p>

---

## Contents

- [Screenshots](#screenshots)
- [Install](#install)
- [Features](#features)
- [How it works](#how-it-works)
  - [Odometer and mileage estimate](#odometer-and-mileage-estimate)
  - [Maintenance schedule](#maintenance-schedule)
  - [Reminders](#reminders)
  - [Entries](#entries)
  - [Photos](#photos)
  - [Fuel consumption and statistics](#fuel-consumption-and-statistics)
  - [Tyres](#tyres)
  - [Documents](#documents)
  - [Advice guide](#advice-guide)
  - [Language](#language)
  - [Data and backup](#data-and-backup)
  - [Entries file format](#entries-file-format)
- [Default maintenance intervals](#default-maintenance-intervals)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Known limitations](#known-limitations)
- [Disclaimer](#disclaimer)

---

## Screenshots

| Overview | Maintenance | My car | Advice |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-overview.png" width="200"> | <img src="docs/screenshots/03-schedule.png" width="200"> | <img src="docs/screenshots/04-car.png" width="200"> | <img src="docs/screenshots/05-advice.png" width="200"> |

| Oil change entry | Entry with photos | First launch | Overview (French) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/09-form-oil.png" width="200"> | <img src="docs/screenshots/13-form-photos.png" width="200"> | <img src="docs/screenshots/08-onboarding.png" width="200"> | <img src="docs/screenshots/02-overview-fr.png" width="200"> |

Screenshots use sample data and placeholder images.

---

## Install

1. Download [`release/BMW-Maintenance-v1.6.apk`](release/BMW-Maintenance-v1.6.apk) on the phone.
2. Open it and allow installation from that source when Android asks.
3. On first launch, enter the current odometer reading and, optionally, the odometer at the last gearbox service.
4. Allow notifications so reminders can be delivered.
5. Log the most recent services with the **+** button. The log starts empty: each schedule item shows *No record* until a service that includes it is logged, or a *Done before log at* value is set.

Requirements: Android 13 (API 33) or later.

Updates install over the previous version and keep all data, provided they are signed with the same key.

---

## Features

| Area | What it does |
|---|---|
| **Overview** | Current odometer, next oil change, items due next, recent history, statistics |
| **Maintenance** | 20 built-in items grouped by status (overdue, due soon, up to date, no record), plus custom items |
| **My car** | Vehicle details, front and rear tyre sets, insurance / technical inspection / vignette expiry dates |
| **Advice** | Guide to the known weak points and good practice for this model |
| **Entries** | Fuel, oil change, service / repair, tyres, paperwork |
| **Photos** | Camera or gallery pictures on any entry, full-screen viewer with zoom |
| **Reminders** | Distance-based heads-ups for maintenance, date-based reminders for documents, weekly odometer prompt |
| **Language** | English and French, switchable at any time |
| **Backup** | Export and import of all data and photos as a .zip file; entries files can be merged |

Interface: dark theme with BMW blue accents, large-title pages, translucent tab bar, bottom sheets for entry forms, spring-based motion and press feedback.

---

## How it works

### Odometer and mileage estimate

- Every entry that includes a kilometre value counts as an odometer reading (fuel, oil change, service, tyres, manual readings).
- The **last reading** is the highest kilometre value logged.
- Between readings, the app **estimates** the current mileage from the average daily distance:
  - The average uses readings from up to 400 days before the last one.
  - It requires at least 14 days and a positive distance between the first and last reading in that window.
  - Estimate = last reading + average km/day × days since the last reading.
- With fewer than two readings at least 14 days apart, the last reading is used as is.
- Estimated values are shown with a `≈` prefix. Saving any reading replaces the estimate with the actual value.
- Readings lower than the last recorded value are flagged in forms and rejected in the odometer sheet.

### Maintenance schedule

Each item has an interval in kilometres, a type (replacement or inspection) and an optional *key check* flag.

**Last done** is the highest odometer among:
- entries that list the item as completed, and
- a manual value, *Done before log at*, for work carried out before the log was started (for example, the last gearbox service).

**Next due** = last done + interval. **Remaining** = next due − current mileage (actual or estimated).

| Status | Condition | Colour |
|---|---|---|
| Overdue | remaining ≤ 0 km | Red |
| Due soon | remaining ≤ 1,000 km | Amber |
| Up to date | remaining > 1,000 km | Green |
| No record | no last-done value | Grey |
| Reminders off | item disabled | Grey |

Items are completed by:
- an **oil change** entry, which always completes *Engine oil & filter*, plus any extra items ticked under *Also done*;
- a **service** entry, with the items ticked under *Work done*;
- a **tyre** entry: rotation completes *Tyre rotation*, alignment completes *Balancing & alignment*, and new tyres can also complete alignment;
- **Log as done…** in an item's detail sheet, which opens a prefilled service entry.

Intervals, the manual last-done value and reminders can be changed per item. Custom items can be added and deleted.

### Reminders

A background check runs about every 12 hours, and also when the app opens and after each entry is saved.

| Type | Trigger |
|---|---|
| Maintenance | 1,000 km, 500 km and 200 km before due, and when due |
| Documents | 30 days, 7 days and 1 day before expiry, on the day, and after expiry |
| Odometer | When no reading has been logged for 7 days; at most once every 7 days |

- Each threshold fires once per due point. When several thresholds are crossed at once, a single notification is sent.
- Logging the work moves the due point and starts a new set of reminders.
- Maintenance reminders are distance-based only; there are no time limits on maintenance items.
- If notifications are not allowed, pending reminders are kept and sent once permission is granted.
- Tapping the odometer reminder opens the odometer sheet directly.

### Entries

All entries have a date, optional cost (MAD), garage and notes. Tap any history row to edit or delete it.

| Type | Fields |
|---|---|
| Fuel | Odometer, litres, total paid, full tank on/off (price per litre is calculated) |
| Oil change | Odometer, cost, oil brand, spec (default BMW LL-04), viscosity (default 5W-30), quantity (default 5.2 L), oil filter, additional items done |
| Service / repair | Odometer, cost, items from the schedule, free-text description |
| Tyres | Action (new, rotation, alignment, tread check), axle, brand and model, size, DOT code, tread depth, cost |
| Paperwork | Document (insurance, technical inspection, vignette), valid-until date, cost |

### Photos

Any entry can hold photos — receipts, invoices, parts, damage — including entries created before this feature existed.

- Open an entry (from **History**, or **+** for a new one) and use **Camera** or **Gallery** in the *Photos* section. Up to 10 photos can be picked at once from the gallery.
- Photos are stored in the app's private storage, turned upright according to the camera orientation and reduced to 2048 px on the long edge (JPEG, quality 85), which keeps receipts legible at a few hundred KB each.
- Tap a photo to open the full-screen viewer: swipe between photos, pinch or double-tap to zoom, tap to show or hide controls. The trash button (top right) or **Remove photo** (bottom) takes it off the entry.
- Changes apply when the entry is saved. **Cancel** discards photos added in that session; photos removed from a saved entry are deleted from storage on save.
- Deleting an entry deletes its photos. Files no longer referenced by any entry are cleaned up when the app starts.
- History rows show up to four thumbnails per entry.

### Fuel consumption and statistics

Consumption uses the **full-to-full** method:

1. Fill-ups are sorted by odometer.
2. Litres are accumulated from one full-tank entry to the next, including any partial fills in between.
3. Consumption for that segment = litres ÷ distance × 100.
4. The average is total litres ÷ total distance over all complete segments.

At least two full-tank entries are needed. Partial fills before the first full tank are ignored.

| Statistic | Calculation |
|---|---|
| Spent this year | Sum of all costs dated in the current calendar year |
| Consumption | Full-to-full average in L/100 km, with the latest segment |
| Fuel cost / km | Fuel cost ÷ distance over complete full-to-full segments with known costs |
| Running cost / km | All costs in the last 12 months ÷ distance covered in that period (needs at least 500 km) |

### Tyres

Tyres are tracked per axle.

- **New tyres** sets the front, rear or both sets: brand, size, DOT code, fitting odometer and initial tread.
- **Rotation** swaps the front and rear sets.
- **Tread check** updates the tread depth of the chosen axle.
- **DOT age** is read from the last four digits (week and year of manufacture).
- Tread is shown green from 4 mm, amber from 3 to 4 mm, red below 3 mm. Tyres six years old or more are highlighted.

### Documents

Insurance, technical inspection (visite technique) and vignette each show their latest valid-until date and the days remaining. Renewing a document is a new paperwork entry; the latest expiry date is used.

### Advice guide

Ten sections specific to the 320d F30 with the N47 engine, each marked *Key point*, *Watch* or *Routine*:

timing chain · engine oil · EGR and swirl flaps · particulate filter · ZF 8HP gearbox · front suspension bushings · run-flat tyres · brakes · cooling · driving habits

Each section lists warning signs and recommended actions, and links to the matching schedule item. Every built-in schedule item also shows a short tip in its detail sheet.

### Language

English and French cover the whole interface, the advice guide, item names and notifications. The language is chosen on first launch and can be changed in **Settings**.

### Data and backup

- All data stays on the device, in a single JSON file in the app's private storage. No account or network access is used.
- **Settings → Export backup** saves a `bmw-maintenance-backup-YYYY-MM-DD.zip` file to any location (Drive, Downloads, USB storage). It contains `data.json` and a `photos/` folder with every photo used by an entry.
- **Settings → Import backup** reads a `.zip` backup (or a `.json` backup from versions 1.0–1.3) and, after confirmation, **replaces** all current data and photos.
- **Settings → Add entries from file** reads an entries file, a `.json` backup or a `.zip` backup and **adds** its entries to the current data, after showing how many are new and how many are updates. An entry whose `id` already exists is replaced, so importing the same file twice does not create duplicates. Photos from a `.zip` are added with their entries. If the incoming entry has no photos, the photos already attached to that entry are kept.
- Backups from older versions are completed automatically with any built-in items they lack.

### Entries file format

Files for **Add entries from file** contain a list of entries:

```json
{
  "format": "bmw-maintenance-entries",
  "version": 1,
  "entries": [
    {
      "id": "2026-03-14-oil",
      "type": "OIL",
      "date": "2026-03-14",
      "km": 270000,
      "cost": 950,
      "garage": "Garage name",
      "oilBrand": "Castrol Edge",
      "oilSpec": "BMW LL-04",
      "oilViscosity": "5W-30",
      "oilLitres": 5.2,
      "itemsDone": ["oil", "air_filter", "cabin_filter"]
    },
    {
      "id": "2026-05-02-tyres",
      "type": "TYRES",
      "date": "2026-05-02",
      "km": 272500,
      "tyreAction": "NEW",
      "axle": "FRONT",
      "tyreBrand": "Pirelli Cinturato P7",
      "tyreSize": "225/50 R17 RFT",
      "tyreDot": "1225",
      "treadMm": 8,
      "itemsDone": ["alignment"]
    }
  ]
}
```

A bare JSON array of entries, or a full backup file, is also accepted.

| Field | Used by | Notes |
|---|---|---|
| `id` | all | Required. Unique text; re-importing the same `id` updates the entry |
| `type` | all | Required. `FUEL`, `OIL`, `SERVICE`, `TYRES`, `PAPER`, `ODOMETER` |
| `date` | all | Required. `YYYY-MM-DD` |
| `km` | all except `PAPER` | Odometer at the time of the entry |
| `cost` | all | Amount in MAD |
| `title`, `notes`, `garage` | all | Free text (`title` is the description of a service) |
| `itemsDone` | `OIL`, `SERVICE`, `TYRES` | Schedule item ids completed (see below); unknown ids are ignored. An oil change should include `oil` |
| `litres`, `fullTank` | `FUEL` | `fullTank` defaults to `true` |
| `oilBrand`, `oilSpec`, `oilViscosity`, `oilLitres`, `filterBrand` | `OIL` | |
| `tyreAction` | `TYRES` | `NEW`, `ROTATION`, `ALIGNMENT`, `TREAD` |
| `axle` | `TYRES` | `FRONT`, `REAR`, `BOTH` |
| `tyreBrand`, `tyreSize`, `tyreDot`, `treadMm` | `TYRES` | `tyreDot` is the last four digits (week + year) |
| `paperKind`, `validUntil` | `PAPER` | `INSURANCE`, `INSPECTION`, `VIGNETTE`; `validUntil` as `YYYY-MM-DD` |
| `photos` | all | File names under `photos/` in a `.zip`. Omit in plain JSON entries files |

Schedule item ids: `oil`, `timing_chain`, `egr`, `dpf`, `air_filter`, `fuel_filter`, `cabin_filter`, `gearbox`, `brake_fluid`, `front_pads`, `rear_pads`, `discs`, `silentblocs`, `alignment`, `rotation`, `coolant`, `belt`, `glow_plugs`, `diff_oil`, `battery`.

---

## Default maintenance intervals

| Item | Type | Interval | Key check |
|---|---|---:|:---:|
| Engine oil & filter | Replacement | 10,000 km | ✓ |
| Timing chain check | Inspection | 10,000 km | ✓ |
| EGR valve, cooler & swirl flaps | Inspection | 40,000 km | ✓ |
| Particulate filter (DPF) check | Inspection | 20,000 km | |
| Air filter | Replacement | 30,000 km | |
| Fuel filter | Replacement | 40,000 km | |
| Cabin filter | Replacement | 20,000 km | |
| ZF 8HP gearbox fluid & pan | Replacement | 80,000 km | |
| Brake fluid | Replacement | 40,000 km | |
| Front brake pads | Replacement | 40,000 km | |
| Rear brake pads | Replacement | 50,000 km | |
| Brake discs check | Inspection | 20,000 km | |
| Front tension strut bushings | Inspection | 20,000 km | |
| Balancing & alignment | Replacement | 10,000 km | |
| Tyre rotation | Replacement | 10,000 km | |
| Coolant | Replacement | 80,000 km | |
| Accessory belt & tensioner | Replacement | 100,000 km | |
| Glow plugs | Replacement | 100,000 km | |
| Rear differential oil | Replacement | 100,000 km | |
| Battery check | Inspection | 20,000 km | |

These are starting values for a high-mileage car and can be edited in the app. The 10,000 km oil interval is shorter than BMW's long-life interval to protect the N47 timing chain. The gearbox interval follows ZF's recommendation of 80,000–100,000 km.

---

## Building from source

**Requirements:** JDK 17, Android SDK with platform 35 and build-tools 35.0.0.

```bash
# Point Gradle to the SDK
echo "sdk.dir=/path/to/android-sdk" > local.properties

# Debug build
./gradlew :app:assembleDebug

# Unit tests (schedule, reminders, fuel, tyres, backup, photos)
./gradlew :app:testDebugUnitTest

# Re-render screenshots into app/build/shots (Robolectric + Roborazzi)
./gradlew :app:recordRoborazziDebug
```

**Signed release build.** Create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=../your-release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Then run `./gradlew :app:assembleRelease`. Without this file, the release build is produced unsigned.

**Stack:** Kotlin 2.0, Jetpack Compose (Material 3), kotlinx.serialization, WorkManager, AndroidX ExifInterface. Release builds use R8 code shrinking.

---

## Project structure

```
app/src/main/java/com/carnet/app/
├── MainActivity.kt          Activity, application class, actions (save, export, import, permissions)
├── data/
│   ├── Model.kt             Entry, ScheduleItem, Settings, AppData
│   ├── Catalog.kt           Built-in items, intervals, tips; pre-loaded history
│   ├── Advice.kt            Advice guide content (EN/FR)
│   ├── Photos.kt            Photo storage, decoding, zip backup read/write
│   └── Repo.kt              JSON storage, save/delete, export and import
├── logic/
│   ├── Engine.kt            Mileage estimate, statuses, reminders, fuel, tyres, statistics
│   └── Fmt.kt               Number, distance, currency and date formatting
├── notify/
│   └── Reminders.kt         Notification channel, periodic worker, reminder posting
└── ui/
    ├── Theme.kt             Colours, type scale, EN/FR helper
    ├── Components.kt        Cards, rows, segmented control, form fields, press feedback
    ├── App.kt               Navigation, tab bar, large-title pages
    ├── Overview.kt          Overview tab
    ├── Schedule.kt          Maintenance tab, item detail, custom items
    ├── Car.kt               My car tab and advice tab
    ├── Forms.kt             Bottom sheets, entry forms, odometer, date picker
    ├── PhotoUi.kt           Photo strip, thumbnails, full-screen viewer
    ├── Settings.kt          Settings, history, first launch
    └── Labels.kt            Icons, colours and titles per entry type

app/src/test/java/com/carnet/app/
├── EngineTest.kt            14 logic tests
├── PhotoBackupTest.kt       5 photo and zip backup tests
└── ScreenshotTest.kt        Rendered screen captures

release/                     Signed APK
docs/screenshots/            Images used in this file
```

The package name `com.carnet.app` is kept so that new versions install over existing ones.

---

## Known limitations

- Verified with unit tests and rendered screenshots. Notification delivery, the system date picker, the camera, the photo picker, the photo viewer gestures and the backup file picker have not been tested on a physical device.
- Maintenance reminders are distance-based only. Items that age with time (brake fluid, coolant) need attention if the car is driven little.
- Costs are recorded in MAD only.

---

## Disclaimer

Independent personal project, not affiliated with or endorsed by BMW AG. BMW is a registered trademark of BMW AG. Maintenance guidance in the app is general information; follow the advice of a qualified workshop for the specific vehicle.
