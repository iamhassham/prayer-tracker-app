# Salah Tracker

A focused, private, offline-first Android app for recording the five daily obligatory prayers.

It does one thing well: it lets you record whether you prayed Fajr, Dhuhr, Asr, Maghrib and Isha,
browse your history on a calendar, and understand your patterns through statistics and locally
generated Smart Insights. There is no account, no server, no analytics, and no internet permission.

---

## Table of contents

- [What the app does](#what-the-app-does)
- [Design system](#design-system)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Folder structure](#folder-structure)
- [Database design](#database-design)
- [Prayer status logic](#prayer-status-logic)
- [Statistics logic](#statistics-logic)
- [Streak logic](#streak-logic)
- [Smart Insights](#smart-insights)
- [Backup, export and import](#backup-export-and-import)
- [Privacy](#privacy)
- [Accessibility](#accessibility)
- [Localization](#localization)
- [Build instructions](#build-instructions)
- [APK location](#apk-location)
- [Install instructions](#install-instructions)
- [Testing](#testing)
- [Verification status](#verification-status)
- [Limitations and future improvements](#limitations-and-future-improvements)

---

## What the app does

| Screen | What you can do |
| --- | --- |
| **Home** | See today's greeting, date and progress; tap any prayer to complete it; long-press (or use the trailing button) to set an exact status; step to any other date; mark all five at once; view your current/best streak and Smart Insights. |
| **Calendar** | Page through months, see each day's state at a glance, select any date and edit that day's five prayers. |
| **Statistics** | Switch between month, year and a custom date range; filter by a single prayer; see completed/missed/expected counts, completion percentage, average per day, perfect days, days with a miss, a per-day bar chart, per-prayer completion bars, and streaks. |
| **Settings** | Light/dark/system theme, optional Material You colours, optional daily reminder, export to JSON or CSV, import a backup, reset all data, and app/privacy/architecture information. |

Everything works with the device fully offline.

---

## Design system

The visual language is "dusk over the masjid": a desaturated teal-green primary, a dusk-indigo that
the gradients fall towards, and antique gold used only as a small accent. Nothing is fully saturated,
because the app is meant to be opened five times a day without becoming tiring.

**Colour and gradients** — [`ui/theme/Color.kt`](app/src/main/java/com/salahtracker/ui/theme/Color.kt)
holds the palette, the status colours and a `SalahGradients` set. Gradients are treated as *brand*
rather than scheme colours, so they stay fixed even when Material You dynamic colour is switched on;
buttons and chips still follow the wallpaper. Light mode washes ivory → pale mint → pale periwinkle;
dark mode goes near-black teal → deep indigo. Both are exposed through
`SalahTheme.gradients` alongside `SalahTheme.statusColors`.

**Ambient backdrop** — [`AppBackdrop`](app/src/main/java/com/salahtracker/presentation/components/AppBackdrop.kt)
sits behind every screen and draws four decorative layers on `Canvas`: the gradient wash, a radial
bloom behind the header, a girih-style eight-point star lattice, and a mosque skyline — central onion
dome, two flanking domes, two minarets, and an arcade whose pointed arches are cut out of the base
band so the gradient shows through them — with a crescent and stars above. Everything is held between
5% and 7% alpha so text contrast is untouched, and the whole stack is a single empty accessibility
node, so screen readers skip it rather than announcing decoration.

**Containers** — one card component,
[`SectionCard`](app/src/main/java/com/salahtracker/presentation/components/SectionCard.kt), used
everywhere. Cards are translucent so the backdrop stays faintly visible through them, separated by a
hairline border rather than heavy elevation, with a soft wide shadow. Its sibling `HeroCard` is the
only gradient-filled container, and is limited to **one per screen** — the day's progress on Home, the
period summary on Statistics. Restricting the saturated fill to a single element is what keeps the
rest of each screen calm.

**Prayer glyphs** — the five prayers get hand-drawn glyphs that track the sun through the day (dawn,
high sun, descending sun, sunset, crescent) in
[`PrayerGlyph.kt`](app/src/main/java/com/salahtracker/presentation/components/PrayerGlyph.kt). They are
drawn rather than taken from an icon set so the five read as one family and the stroke weight stays
correct at checklist sizes. Each row also shows the Arabic name (الفجر, الظهر, العصر, المغرب, العشاء),
marked `translatable="false"` since they are proper nouns in Arabic script.

**Hijri date** — Home and Calendar show the Islamic date under the Gregorian one via
`Formatters.hijriDate()`, which uses the platform's `HijrahChronology` (the tabular Umm al-Qura
calendar, available natively from API 26). This can differ by a day from a local moon sighting, so it
is **only ever displayed**, never used for a calculation or stored in a record, and it is rendered
alongside the Gregorian date rather than instead of it.

**Motion** — deliberately restrained: a 180 ms cross-fade between tabs, staggered segment fills on the
progress bar, a 720 ms eased sweep on the completion rings, and colour/scale transitions on a prayer
row when its status changes. No sliding, bouncing or looping animation anywhere.

**App icon** — an original illustration of a child in a white shalwar kameez and topi standing in
salah on a prayer mat, over the same teal-to-indigo gradient the hero cards use. Authored as vector
drawables (background / foreground / monochrome) so it is crisp at every density, supports Android
13+ themed icons, and adds no raster assets to the APK. All artwork sits inside a circle of radius 36
in the 108×108 viewport, so nothing is cropped by round, squircle or teardrop launcher masks.

---

## Tech stack

Actual versions used in this build (see [`gradle/libs.versions.toml`](gradle/libs.versions.toml)):

| Component | Version |
| --- | --- |
| Kotlin | 2.0.21 |
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.9 (wrapper) |
| Compose Compiler plugin | 2.0.21 (Kotlin-bundled) |
| Compose BOM | 2024.11.00 |
| Material 3 | via Compose BOM |
| Navigation Compose | 2.8.4 |
| Room | 2.6.1 (KSP 2.0.21-1.0.28) |
| DataStore Preferences | 1.1.1 |
| Lifecycle (ViewModel / runtime-compose) | 2.8.7 |
| Activity Compose | 1.9.3 |
| Coroutines | 1.9.0 |
| kotlinx.serialization JSON | 1.7.3 |
| JUnit 4 | 4.13.2 |
| AndroidX Test / Espresso | 1.2.1 / 3.6.1 |
| JDK | 17 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 |

Patterns: **MVVM**, **repository pattern**, **use cases**, **Kotlin Flow / StateFlow**, **Gradle Kotlin DSL**.

`minSdk 26` is deliberate: it makes `java.time` available natively, so no desugaring workarounds are
needed for a date-driven app.

Third-party libraries are limited to AndroidX/Jetpack plus `kotlinx.serialization` (used for the
JSON backup format). Dependency injection is a hand-written container rather than a framework,
because the graph is small and entirely local.

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│ UI (Jetpack Compose)                                     │
│   HomeScreen · CalendarScreen · StatisticsScreen ·       │
│   SettingsScreen · shared components                     │
│   - stateless, receives state + callbacks                │
└───────────────────────────┬──────────────────────────────┘
                            │ StateFlow / events
┌───────────────────────────▼──────────────────────────────┐
│ ViewModel                                                │
│   HomeViewModel · CalendarViewModel ·                    │
│   StatisticsViewModel · SettingsViewModel                │
│   - holds selection state, exposes immutable UiState     │
└───────────────────────────┬──────────────────────────────┘
                            │
┌───────────────────────────▼──────────────────────────────┐
│ Use cases / domain services                              │
│   GetStatisticsUseCase · GetMonthOverviewUseCase ·       │
│   GenerateInsightsUseCase · Export/ImportPrayerData      │
│   StatisticsCalculator · StreakCalculator ·              │
│   PrayerStatusResolver · LocalInsightEngine              │
│   - pure Kotlin, no Android dependency                   │
└───────────────────────────┬──────────────────────────────┘
                            │ domain interfaces
┌───────────────────────────▼──────────────────────────────┐
│ Repository                                               │
│   PrayerRepositoryImpl · SettingsRepositoryImpl          │
│   - maps entities ↔ domain, resolves derived statuses    │
└───────────────────────────┬──────────────────────────────┘
                            │
┌───────────────────────────▼──────────────────────────────┐
│ Local data sources                                       │
│   Room (prayer_records)   ·   DataStore (preferences)    │
└──────────────────────────────────────────────────────────┘
```

Rules the codebase follows:

- Composables never touch Room, DataStore, or perform I/O. They receive state and emit callbacks.
- ViewModels only talk to repositories and use cases.
- All statistics, streak and insight logic lives in pure Kotlin objects with no Android imports,
  which is why it is covered directly by JVM unit tests.
- Every database read is a bounded range query. No screen loads the whole history.
- Database work runs on `Dispatchers.IO` via `withContext` / `flowOn` inside the repository.
- Dependencies are constructed once in [`AppContainer`](app/src/main/java/com/salahtracker/di/AppContainer.kt)
  and handed to ViewModels by a single
  [`SalahViewModelFactory`](app/src/main/java/com/salahtracker/presentation/ViewModelFactories.kt).
  The database is created lazily, so cold start does not open it until something reads data.

---

## Folder structure

```
app/src/main/java/com/salahtracker/
├── data/
│   ├── backup/            JSON + CSV backup models and (de)serialization
│   ├── local/
│   │   ├── dao/           PrayerRecordDao — all range-bounded queries
│   │   ├── database/      SalahDatabase + migration registry
│   │   └── entity/        PrayerRecordEntity + domain mapping
│   ├── preferences/       SettingsRepositoryImpl (DataStore)
│   └── repository/        PrayerRepositoryImpl (Room)
├── di/                    AppContainer — manual dependency graph
├── domain/
│   ├── insight/           InsightEngine abstraction + LocalInsightEngine
│   ├── model/             Prayer, PrayerStatus, DayRecord, DateRange,
│   │                      PeriodStatistics, StreakInfo, PrayerStatusResolver
│   ├── repository/        Repository interfaces (the domain's contracts)
│   ├── statistics/        StatisticsCalculator, StreakCalculator
│   └── usecase/           Statistics, month overview, insights, export/import
├── notification/          ReminderScheduler, ReminderReceiver, BootReceiver
├── presentation/
│   ├── calendar/          CalendarScreen, CalendarViewModel, MonthGrid
│   ├── components/        Reusable UI: checklist item, status picker, cards,
│   │                      progress indicators, insights card, empty state
│   ├── home/              HomeScreen, HomeViewModel
│   ├── navigation/        Destination enum, SalahApp shell + NavHost
│   ├── settings/          SettingsScreen, SettingsViewModel, time picker
│   └── statistics/        StatisticsScreen, ViewModel, chart, range picker
├── ui/theme/              Colour palette, typography, shapes, SalahTheme
├── utils/                 Clock abstraction, locale-aware Formatters
├── MainActivity.kt        Compose host, share/import plumbing, reminders
└── SalahTrackerApplication.kt

app/src/test/              JVM unit tests (status logic, statistics, streaks,
                           insights, backup serialization)
app/src/androidTest/       Instrumentation tests (DAO, repository, Home UI)
app/schemas/               Exported Room schema JSON
tools/                     generate-release-keystore.sh
```

---

## Database design

One Room entity, `prayer_records` — one row per (date, prayer) that the user has explicitly recorded.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | INTEGER, PK autoincrement | Surrogate key. |
| `date` | TEXT, not null | ISO-8601 (`2026-09-30`). Sorts and `BETWEEN`-compares chronologically in SQLite. Never a formatted UI string. |
| `prayer` | TEXT, not null | Enum name: `FAJR`, `DHUHR`, `ASR`, `MAGHRIB`, `ISHA`. |
| `status` | TEXT, not null | Enum name: `COMPLETED` or `MISSED` (see below). |
| `completed_at` | INTEGER, nullable | Epoch millis, set when a prayer is marked completed. |
| `created_at` | INTEGER, not null | Epoch millis. Preserved across updates. |
| `updated_at` | INTEGER, not null | Epoch millis. |

Indexes:

- `UNIQUE (date, prayer)` — makes duplicate records structurally impossible. Upserts look up the
  existing row by this pair and reuse its `id` and `created_at`.
- `(date)` — powers the range queries used by every screen.
- `(prayer)` — supports per-prayer filtering.

**Sparse storage.** `PENDING` is never written. A prayer with no row is *derived* as pending or
missed depending on the date (see next section). Setting a prayer back to pending deletes its row.
This keeps the database small (a year of perfect tracking is ~1,825 rows) and makes the status rules
unambiguous.

**Migrations.** The schema is exported to `app/schemas/` (`room.schemaLocation` KSP argument).
Version 1 is the initial schema and
[`SalahDatabaseMigrations.ALL`](app/src/main/java/com/salahtracker/data/local/database/SalahDatabaseMigrations.kt)
is currently empty. Every future schema change adds a `Migration(n, n + 1)` there.
`fallbackToDestructiveMigration` is deliberately **never** enabled — prayer history is
irreplaceable.

---

## Prayer status logic

This is the part that must not be naive, so it lives in one place:
[`PrayerStatusResolver`](app/src/main/java/com/salahtracker/domain/model/PrayerStatusResolver.kt).

Rules, in priority order:

1. **An explicit stored record always wins.** This is what makes historical editing possible, and
   what lets you deliberately mark one of today's prayers as missed.
2. With no record, a prayer on a **future date** is `PENDING`.
3. With no record, a prayer **today** is `PENDING` — the day is not over, so nothing is assumed.
4. With no record, a prayer on a **past date** is `MISSED`.

So an unchecked checkbox is *not* permanently "missed": it only becomes missed once the day has
passed, and even then you can open that date and change it. Any past day can be edited from the
Calendar screen (select the date, then tap or long-press a prayer).

Tap behaviour on the checklist:

| Current effective status | Date | Tap result |
| --- | --- | --- |
| Pending / Missed | any | `COMPLETED` |
| Completed | today or future | `PENDING` (row deleted) |
| Completed | past | `MISSED` (undoing a past day means you did miss it) |

Long-press, or the trailing button, opens a sheet to choose `COMPLETED` / `PENDING` / `MISSED`
explicitly for that exact date, so no interaction can leave an ambiguous state.

---

## Statistics logic

Implemented in [`StatisticsCalculator`](app/src/main/java/com/salahtracker/domain/statistics/StatisticsCalculator.kt).
It walks every date in the requested range, resolves all five prayers through `PrayerStatusResolver`,
and accumulates:

| Figure | Definition |
| --- | --- |
| `completed` | Prayers resolved as completed. |
| `missed` | Prayers resolved as missed — explicit misses plus unrecorded prayers on past days. |
| `pending` | Prayers still undecided: today's unmarked prayers and all future days. |
| `expected` | `5 × elapsedDays`, where `elapsedDays` counts days in the range up to and including today. Future days add nothing. |
| `completionRate` | `completed / (completed + missed)`. **Pending prayers are excluded**, so a day still in progress never drags the percentage down. `null` when nothing is decided yet — the UI then shows `—` rather than a misleading `0%`. |
| `averageCompletedPerDay` | `completed / elapsedDays`, `null` when no day has elapsed. |
| `perfectDays` | Days where all five were completed. |
| `daysWithMissed` | Days with at least one missed prayer. |
| `perPrayer` | The same completed / missed / pending counts, per prayer, each with its own rate. |

Range handling:

- Months and years are derived from an anchor date (`YearMonth.atEndOfMonth()`, `DateRange.year`),
  so **28/29/30/31-day months and leap years are handled by `java.time`** rather than arithmetic.
- **Partial months and partial years** work because the calculator only ever iterates the dates it
  is given; nothing is rounded to month boundaries.
- A **reversed range** (start after end) is treated as empty and `DateRange.normalised()` swaps the
  bounds; the custom-range picker also swaps them before they reach the ViewModel. An empty range
  returns `PeriodStatistics.empty` instead of throwing.
- **No recorded data** produces `hasData == false`, and the screen shows a contextual empty state
  rather than a wall of zeroes.

All percentages and counts come from the database on every read. Nothing is cached, hardcoded or
faked.

---

## Streak logic

Implemented in [`StreakCalculator`](app/src/main/java/com/salahtracker/domain/statistics/StreakCalculator.kt).

- A **full-prayer streak** counts consecutive days on which **all five** prayers are completed.
- A **per-prayer streak** counts consecutive days on which that one prayer is completed.
- The **current** streak is measured backwards from today, and **today is a grace day**: if today
  does not qualify yet, the streak is measured from yesterday instead. An unfinished day therefore
  never appears to break a streak — but once the day has passed without qualifying, the streak is
  broken.
- The **best** streak is the longest qualifying run anywhere in the stored history, and is never
  reported as smaller than the current streak.
- Streaks are always computed over the whole history (first recorded date → today), not the selected
  statistics range, because a "current streak" that changed when you switched range filters would be
  meaningless.

---

## Smart Insights

Smart Insights are **deterministic statistics computed on your device**. There is no cloud LLM, no
API key, no subscription, no backend, and no bundled ML model. The app is not pretending otherwise —
the card itself says "Generated on this device from your own history".

[`InsightEngine`](app/src/main/java/com/salahtracker/domain/insight/InsightEngine.kt) is an interface;
the shipped implementation is
[`LocalInsightEngine`](app/src/main/java/com/salahtracker/domain/insight/LocalInsightEngine.kt).
The abstraction exists so an alternative (for example an on-device model) could be added later
without touching the UI or ViewModels — but nothing in the app depends on that ever happening.

Insight types generated from the last 30 days:

- **Weakest prayer** — the lowest per-prayer completion rate, when it is below 90%.
- **Active streak** — your current full-prayer streak, when there is one.
- **Trend** — percentage-point change versus the previous window of equal length.
- **Perfect days** — how many days in the window had all five completed.
- **Strongest prayer** — the highest rate, when it is at least 60% and differs from the weakest.

At most four are shown, ordered by how actionable they are. Two guards keep the output honest:

1. **Analysis never reaches back before your first recorded day.** Otherwise days from before you
   started tracking would count as missed, and a brand-new user would be told their Fajr completion
   is 0%.
2. **A minimum of ten explicitly recorded prayers is required**, and the trend is skipped unless the
   comparison window is genuinely covered by history. Below that the app says "keep logging" rather
   than inventing conclusions from two data points.

Insights are modelled as data (`sealed interface Insight`), not pre-formatted strings, so all wording
resolves through Android string resources and stays localisable.

---

## Backup, export and import

Export writes the file into the app's private cache and hands it to a share target you pick, via a
`FileProvider`. No storage permission is requested and nothing is uploaded by the app.

**JSON** (grouped by day; prayers you never recorded are simply absent):

```json
{
  "formatVersion": 1,
  "app": "SalahTracker",
  "exportedAt": "2026-09-30T18:20:00Z",
  "days": [
    {
      "date": "2026-09-30",
      "prayers": {
        "fajr": "completed",
        "dhuhr": "completed",
        "asr": "missed",
        "maghrib": "completed",
        "isha": "completed"
      }
    }
  ]
}
```

**CSV**:

```csv
date,prayer,status,completed_at
2026-09-30,fajr,completed,2026-09-30T05:12:00Z
2026-09-30,asr,missed,
```

Import detects the format from the content, and is deliberately lenient about rows while strict about
files: unparseable rows are counted as `skipped` and reported, so a partially corrupt file still
restores what it can. Failures are classified as `MALFORMED`, `EMPTY`, `UNSUPPORTED_VERSION` or
`UNREADABLE` and surfaced as a plain-language message — never a crash. Imports **merge** by default,
so importing on a device that already has history cannot silently destroy it; duplicate
`(date, prayer)` pairs are resolved by upsert.

---

## Privacy

- No account, no sign-in, no backend, no cloud database.
- No analytics SDK, no advertising SDK, no crash reporter.
- **No `INTERNET` permission is declared**, so the app is incapable of transmitting your history.
  You can confirm this yourself: `aapt2 dump badging <apk> | grep INTERNET` returns nothing.
- The only permissions requested are `POST_NOTIFICATIONS` (for the optional daily reminder) and
  `RECEIVE_BOOT_COMPLETED` (to re-register that reminder after a restart). No location permission.
- Your prayer history stays in the app's private database and leaves the device only when you
  explicitly export and share it.

---

## Accessibility

- Status is always conveyed by **icon + text label + colour**, never colour alone. A completed prayer
  reads "Completed" and shows a filled check; a missed one reads "Missed".
- Calendar cells carry a spoken summary ("30 Sep 2026, 4 of 5 completed, 1 missed") and use countable
  pips rather than relying on hue.
- Each checklist row is a single merged accessibility node announcing prayer plus status.
- Each checklist row additionally carries a colour rail down its leading edge, so a day's state is
  readable from the edge of the screen without reading any text.
- Touch targets are at least 48dp (checklist rows are 72dp minimum).
- The bar chart is one accessibility node with a summary instead of hundreds of unreadable bars.
- Typography uses `sp` throughout, so system font scaling applies.
- The decorative backdrop layers are clamped to 5–7% alpha and are a single empty semantics node, so
  they affect neither contrast nor screen-reader output.

---

## Localization

All user-visible text lives in [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml)
— there are no hardcoded UI strings in composables. Dates, times, numbers and percentages are
formatted through [`Formatters`](app/src/main/java/com/salahtracker/utils/Formatters.kt), which
resolves the locale at call time. The calendar's first day of week comes from `WeekFields.of(locale)`.
`android:supportsRtl="true"` is set and directional icons use the auto-mirrored variants, so adding
Urdu (`values-ur`) or Arabic (`values-ar`) is a matter of adding a strings file.

---

## Build instructions

Requirements: **JDK 17** and the **Android SDK** with platform 35 and build-tools 35.0.0.
Point Gradle at your SDK via `local.properties` (`sdk.dir=/path/to/Android/sdk`) or `ANDROID_HOME`.

```bash
# Debug APK
./gradlew assembleDebug

# Release APK (signed if keystore/release.jks exists)
./gradlew assembleRelease

# Both, plus unit tests
./gradlew assembleDebug assembleRelease testDebugUnitTest
```

### Signing

No signing key or password is included in this repository. To build a signed release APK, you have to
add your own:

1. Copy the example file:
   ```bash
   cp keystore.properties.example keystore.properties
   ```
2. Open `keystore.properties` and set your own alias and password (at least 6 characters; use the same
   value for the store and key passwords).
3. Generate your key, which is written to `keystore/release.jks`:
   ```bash
   ./tools/generate-release-keystore.sh
   ```
4. Build:
   ```bash
   ./gradlew assembleRelease
   ```

You can set `SALAH_KEYSTORE_PASSWORD`, `SALAH_KEY_ALIAS` and `SALAH_KEY_PASSWORD` as environment
variables instead of using the file.

`keystore.properties` and `keystore/` are git-ignored. Never commit them, and back them up somewhere
safe: without the same key you cannot update an installed copy of the app.

If the key or any value is missing, `assembleRelease` still builds, but produces an **unsigned** APK
that Android will refuse to install. Debug builds need none of this.

Release builds run R8 with resource shrinking, which is why the release APK is ~1.7 MB versus ~18 MB
for debug.

---

## APK location

Gradle's output paths:

```
app/build/outputs/apk/release/app-release.apk     ← signed release build
app/build/outputs/apk/debug/app-debug.apk         ← debug build
```

APK files are not included in the repository, so build them first.

---

## Install instructions

### Over ADB

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Manually on the phone

1. Copy `app/build/outputs/apk/release/app-release.apk` to the phone (USB, Google Drive, AirDrop-equivalent,
   email to yourself — anything).
2. Open it with the phone's file manager.
3. Android will ask permission to install apps from that source; allow it for that app only.
4. Tap **Install**, then open **Salah Tracker**.

Requires **Android 8.0 (API 26)** or newer. The app works with the device in airplane mode.

---

## Testing

```bash
# JVM unit tests (no device needed)
./gradlew testDebugUnitTest

# HTML report
open app/build/reports/tests/testDebugUnitTest/index.html

# Instrumentation tests (requires a connected device or running emulator)
./gradlew connectedDebugAndroidTest

# Android Lint
./gradlew lintDebug
```

**Unit tests — 59 tests, all passing.**

| Suite | Covers |
| --- | --- |
| `PrayerStatusResolverTest` | Past/today/future derivation, explicit records overriding derivation, stored `PENDING` treated as no record, full-day resolution. |
| `StatisticsCalculatorTest` | Daily/monthly/yearly/custom totals, expected vs pending, today not counted as missed, month lengths, leap years (2028-02-29), month and year boundaries, partial ranges, per-prayer isolation, mixed statuses, empty and reversed ranges, no-data handling. |
| `StreakCalculatorTest` | One-day and multi-day streaks, broken streaks, today as grace day, current vs best, per-prayer streaks, full-five requirement, month/year/leap-day boundaries. |
| `LocalInsightEngineTest` | Empty and sparse history guards, analysis bounded by first recorded date, weakest/strongest prayer, perfect days, active streak, positive and negative trends, trend suppression, output cap, determinism. |
| `BackupSerializerTest` | JSON and CSV round trips, lowercase day-grouped output, pending excluded, malformed/empty/unsupported-version failures, unknown fields ignored, partially corrupt files, headerless CSV, short rows, timestamp preservation, case-insensitive keys. |

**Instrumentation tests — written, not executed in this environment** (no device or emulator was
available; see [Verification status](#verification-status)).

| Suite | Covers |
| --- | --- |
| `PrayerRecordDaoTest` | Insert, update, retrieve by date, upsert preserving `created_at`, unique-index duplicate prevention, bounded and ordered range queries, targeted delete, delete-all, earliest-date query. |
| `PrayerRepositoryTest` | Persisting a completion, pending today vs missed in the past, clearing removing the row, toggle round trips, past-day undo becoming missed, editing historical records, mark-day-completed, resolved range reads, import merge/replace/dedupe, reset, explicit-vs-derived statuses. |
| `HomeScreenTest` | All five prayers listed, progress text, tapping to complete, tapping again to undo, mark-all, and completion shown as a text label rather than colour alone. |

---

## Verification status

Honest account of what was and was not verified on this machine:

| Item | Status |
| --- | --- |
| Gradle dependencies resolve | ✅ Verified |
| Debug build compiles | ✅ Verified |
| Release build compiles (R8 + resource shrinking) | ✅ Verified |
| Unit tests | ✅ 59/59 passing |
| Android Lint (release) | ✅ 0 errors |
| Debug APK generated | ✅ `app/build/outputs/apk/debug/app-debug.apk` (18.5 MB) |
| Release APK generated | ✅ `app/build/outputs/apk/release/app-release.apk` (1.8 MB) |
| Release APK signed | ✅ Verified with `apksigner` (v2 + v3 schemes) |
| APK manifest sane | ✅ `com.salahtracker`, versionName 1.0.0, minSdk 26, launcher activity present |
| Adaptive icon present in APK | ✅ All three layers (background / foreground / monochrome) resolve to drawables |
| No `INTERNET` permission | ✅ Verified in the built APK |
| No API key, no backend | ✅ By construction — the app has no network code at all |
| Instrumentation tests executed | ❌ **Not run** — no device or emulator available in this environment |
| Runtime appearance of the redesign | ❌ **Not verified by me** — the new theme, backdrop and icon compile and are packaged, but I have never seen them rendered on a device. The icon artwork was checked by rendering the vector drawables directly; the screens were not. |
| Runtime behaviour on a physical device | ❌ **Not verified by me** — the APK builds, is signed and is install-ready, but I could not launch it |

To close the last two items on your own machine, connect a phone with USB debugging enabled, or start
an emulator, then run:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
./gradlew connectedDebugAndroidTest
```

---

## Limitations and future improvements

Intentionally excluded from this version:

- **Prayer times.** The app tracks whether you prayed, not when prayers occur. No location
  permission, no calculation method, no Qibla. The reminder is a single local nudge at a time you
  choose, not per-prayer adhan timing.
- **Per-prayer reminders.** The notification layer (`ReminderScheduler` → `ReminderReceiver`) is
  structured so five reminders, or real prayer times, could be scheduled later without touching the
  rest of the app.
- **Hijri calendar as a first-class calendar.** The Islamic date is *displayed* under the Gregorian one
  on Home and Calendar, but the month grid, statistics periods and all stored records remain Gregorian.
  The displayed date comes from the platform's tabular Umm al-Qura calendar, which can be a day off a
  local moon sighting, so it is treated as a label and nothing more.
- **Cloud sync.** Deliberately absent. Export/import is the portability story.
- **Qada tracking.** Missed prayers are recorded but there is no separate make-up workflow.
- **Sunnah, Witr, Tahajjud.** Only the five obligatory prayers are tracked, to keep the product
  focused.
- **Widgets, wear support, app shortcuts.**
- **Screenshot/baseline-profile tests.** A baseline profile is generated by AGP but not tuned.

Known rough edges:

- A single daily reminder uses an inexact repeating alarm, so delivery can drift by a few minutes.
  That is deliberate — it avoids requesting exact-alarm permission for a nudge that does not need
  second accuracy.
- Signing keys, passwords and APKs are not committed; see [Signing](#signing).
- The app follows the device timezone, read on every call via the `Clock` abstraction. Travelling
  across timezones can therefore shift which calendar day "today" is, which is the expected
  behaviour for a local-date tracker.
