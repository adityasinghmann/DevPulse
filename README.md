# DevPulse

**One streak for all your coding.** DevPulse pulls your public GitHub, LeetCode and Codeforces
activity into a single offline-first dashboard: a combined streak, a contribution heatmap,
a Codeforces rating curve, a home-screen widget and an evening reminder before your streak breaks.

Built with Kotlin, Jetpack Compose and Material 3. No login: it reads public profiles only.

| Dashboard | Light theme | Offline | Handles | First launch |
| --- | --- | --- | --- | --- |
| <img src="docs/screenshots/dashboardDark.png" width="180"> | <img src="docs/screenshots/dashboardLight.png" width="180"> | <img src="docs/screenshots/offlineError.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/emptyState.png" width="180"> |

<details><summary>Full dashboard (scrolled)</summary>

<img src="docs/screenshots/dashboardFull.png" width="320">

</details>

Screenshots are rendered from the real Compose screens by Paparazzi screenshot tests with sample data
(`ScreenshotTest.kt`), and CI re-renders them on every UI change.

| Feature | How it's built |
| --- | --- |
| Combined streak + 20-week heatmap | Room aggregates per-platform daily counts with `SUM ... GROUP BY`; heatmap is a single `Canvas` draw pass |
| Platform cards | Retrofit + kotlinx.serialization against GitHub REST, LeetCode GraphQL and the Codeforces API, fetched in parallel |
| Works offline | Room is the single source of truth; the UI only observes `Flow`s from the database, network only writes to it |
| Background sync | WorkManager periodic job (3 h, network + battery constraints, exponential backoff), injected with Hilt |
| Streak reminder | After 7 pm, if the streak is alive but nothing is logged today, one notification per day |
| Home-screen widget | Jetpack Glance widget refreshed after every sync |
| Rating chart | Custom `Canvas` line chart, no chart library |

## Architecture

```mermaid
flowchart LR
    UI[Compose screens] -->|events| VM[ViewModels]
    VM -->|StateFlow| UI
    VM --> Repo[DevPulseRepository]
    Worker[SyncWorker] --> Repo
    Widget[Glance widget] --> Repo
    Repo -->|observe| Room[(Room DB)]
    Repo -->|parallel fetch| APIs[GitHub / LeetCode / Codeforces]
    APIs -->|map to domain, upsert| Room
    Repo --> DS[DataStore: handles]
```

```
app/src/main/java/.../devpulse
├── domain/        Models, StreakCalculator (pure Kotlin)
├── data/
│   ├── remote/    Retrofit APIs + DTOs
│   ├── local/     Room entities, DAO, database
│   ├── settings/  DataStore for handles
│   └── repository/ Repository (sync + observe) and pure DTO -> domain mappers
├── di/            Hilt modules
├── work/          SyncWorker, StreakNotifier
├── widget/        Glance widget
└── ui/            Dashboard, Settings, reusable cards and Canvas charts
```

### Design decisions

- **Offline-first, single source of truth.** Screens never read the network. A sync writes to Room
  inside a transaction, and every screen updates from the database `Flow`. Opening the app with no
  connection shows the last data plus a non-blocking error banner.
- **Failure isolation.** Each platform syncs in its own `async` and reports its own error. LeetCode
  being down does not stop GitHub and Codeforces from updating.
- **History that outlives the API.** GitHub's events feed only covers 90 days. Activity rows are
  upserted, not replaced, so the heatmap keeps growing past that window. Changing a handle clears
  that platform's history.
- **Time zones done right.** LeetCode's calendar keys are UTC midnights; Codeforces and GitHub
  timestamps are converted to the phone's zone. Both rules are unit-tested.
- **Testable by construction.** Mapping and streak logic are pure Kotlin; the ViewModel depends on a
  repository interface and an injected `Clock`.

## Run it

1. Open the folder in Android Studio (Ladybug or newer) and let Gradle sync.
2. Run the `app` configuration on a device or emulator (Android 8.0+).
3. Tap **Add handles**, enter your usernames, then pull to refresh.
4. Long-press the home screen → Widgets → DevPulse to add the streak widget.

No laptop horsepower? Push to GitHub: the **Android CI** workflow runs the tests and uploads a
debug APK as a build artifact.

## Tests

```
./gradlew testDebugUnitTest
```

- `StreakCalculatorTest`: streak rules (alive until midnight, gaps, longest run, merging platforms)
- `MappersTest`: API parsing, UTC vs local days, de-duplicated solved counts, fork filtering
- `DashboardViewModelTest`: empty state, sync on open, per-platform errors, re-sync on handle change, reminder rule
- `ScreenshotTest`: Paparazzi renders each screen on the JVM; `./gradlew recordPaparazziDebug` updates the images

## Tech

Kotlin 2.0 · Jetpack Compose · Material 3 · Navigation (type-safe) · Hilt · Room · DataStore ·
WorkManager · Glance · Retrofit · OkHttp · kotlinx.serialization · Coroutines/Flow · JUnit · GitHub Actions

## Roadmap

- Paging for full Codeforces history and a per-problem tag breakdown
- Compose UI interaction tests
- Optional GitHub token for the full contribution calendar via GraphQL
