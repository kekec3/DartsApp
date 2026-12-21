# Darts — Architecture & Implementation Reference

Prepared as a defense cheat-sheet: what is implemented, where it lives, and how the pieces talk
to each other. Package root: `com.example.darts` (`app/src/main/java/com/example/darts/`).

Scale: ~13.4k lines of Kotlin in `main`, ~3.0k lines in unit tests, 264 unit tests across 15 test
classes.

---

## 1. Technology stack

| Concern | Choice | Where declared |
|---|---|---|
| Language / UI | Kotlin + Jetpack Compose (Material 3) | `app/build.gradle.kts` |
| Architecture | MVVM + repository layer, unidirectional state (StateFlow) | `viewModel/`, `db/repositories/` |
| DI | Hilt (Dagger), KSP annotation processing | `DartsApplication`, `di/` |
| Persistence | Room (SQLite), DB version 7 | `db/` |
| Preferences | SharedPreferences wrapper | `db/repositories/SettingsRepository.kt` |
| Navigation | Navigation-Compose, **type-safe routes** (`@Serializable` data classes) | `ui/navigation/` |
| Maps | `maps-compose` + Play Services Location | `ui/screens/MapScreen.kt`, `di/LocationModule.kt` |
| Camera / vision | CameraX + ML Kit barcode scanning | `ui/screens/score_entry/CameraArRecommendationScreen.kt`, `ui/components/QrCameraScanner.kt` |
| Speech | Android `SpeechRecognizer` + custom fuzzy parser | `utils/VoiceInputManager.kt`, `utils/CommandParser.kt` |
| P2P sharing | Google Nearby Connections + QR token handshake | `network/NearbyManager.kt` |
| Serialization | Gson (payloads, turn history), kotlinx.serialization (nav routes) | `dto/`, `db/repositories/DartsExportRepository.kt` |
| Testing | JUnit4, MockK, kotlinx-coroutines-test | `app/src/test/` |

`minSdk 24`, `targetSdk 36`, `compileSdk 36`.

---

## 2. Layering and data flow

```
Composable screen  ──user intent──▶  ViewModel  ──▶  GameEngine (pure Kotlin, no Android)
      ▲                                  │
      │  StateFlow<*DisplayState>        └──▶  Repository ──▶  DAO ──▶  Room / SharedPreferences
      └──────────────────────────────────────────────────────────────────────┘
```

Key rules the code follows:

* **Composables are stateless w.r.t. domain data.** They receive a `*DisplayState` and emit lambdas.
* **Game rules live in `engine/`, which has no Android dependencies** — that is why the engines are
  the most heavily unit-tested part of the project (159 tests). The engine also owns the game model
  (`GameState`, `PlayerState*`, `GameMode`), so nothing in `engine/` imports from `viewModel/`.
* **ViewModels translate** engine state → display state (`refresh()` / `mapPlayer()`), and persist
  results through repositories. The shared game lifecycle lives once, in `BaseGameViewModel`.
* **Navigation is driven by events**, not by the screen: the ViewModel emits
  `GameNavigationEvent.LegSummary` / `.MatchSummary` on a `SharedFlow`; `GameScreen` collects it and
  calls the navigation lambdas supplied by `NavGraph`.

---

## 3. Entry points and app shell

| File | Responsibility |
|---|---|
| `DartsApplication.kt` | `@HiltAndroidApp`. On startup deletes unfinished + guest games (`cleanupUnfinishedGames`) on the injected `@ApplicationScope` coroutine scope. |
| `MainActivity.kt` | Single activity. Animated splash screen exit, edge-to-edge, `Scaffold` + bottom bar visibility rules, runtime permission request for Nearby (Bluetooth/Wi-Fi/location, version-gated), and `.darts` file intent handling for cold (`onCreate`) and warm (`onNewIntent`) starts. |
| `ui/navigation/Destinations.kt` | All routes as `@Serializable` objects / data classes — arguments are typed, no string keys. |
| `ui/navigation/NavGraph.kt` | The whole `NavHost`. Wires every screen; `gameRoute(mode, …)` picks the X01 / Cricket / Halve It route, and the private `GameRouteContent` wires all three game routes the same way (load, leg/match summary navigation, leaving the game). Also holds the *auto-navigation* effect that jumps to the import screen when a `.darts` payload is staged. |
| `ui/components/DartsBottomBar.kt` | Bottom navigation (Home / Battles / Players / Share) with back-stack handling. |
| `ui/theme/` | `Color.kt` (the whole palette: blacks, `LimePrimary`, `AccentGreen`, text, `DividerColor`), `Theme.kt` (dark-only scheme), `Type.kt`, `Shapes.kt`, `AppIcons.kt`. |
| `ui/components/` | Composables shared by several screens: `PlayerCard`, `SettingsRows`, `GradientActionButton`, `StatTile`, `PlayerStatItem`, `PlayerAvatar`, `QrCodeImage`, `QrCameraScanner`, `DartsBottomBar`. |

---

## 4. Domain model — `db/`

### Entities (`db/entities/`)

| Entity | Table | Notes |
|---|---|---|
| `Player` | `players` | username + avatar path. |
| `Battle` | `battles` | A series/session grouping games. `QuickPlay*` battles are hidden from the UI by DAO queries. |
| `Participate` | `participate` | Join table Player ↔ Battle, composite PK, cascading FKs. |
| `Game` | `games` | Belongs to a battle; `type` (`GameMode.typeKey`: `x01`/`cricket`/`halve_it`), `location` ("lat,lng"), `finished`, `history` (JSON turn log). |
| `Moment` | `moments` | Photo / audio / emoji captured during a game, anchored to a `turnNumber` (number of turns already played; 0 = before the first turn). Enum stored via `MomentConverters`. |
| `PlayerLegStats` | `player_leg_stats` | Immutable per-leg snapshot written once at leg end. |
| `PlayerCareerStats` | `player_career_stats` | One upserted row per player: lifetime X01 totals. Derived values (average, win rate, checkout %) are extension properties in `PlayerCareerStatsExt.kt`. |

`db/DartsDatabase.kt` — Room database (version 7, `fallbackToDestructiveMigration`, `exportSchema = false`).

### DAOs (`db/daos/`)
`PlayerDAO`, `BattleDAO`, `GameDAO`, `ParticipateDAO`, `MomentDAO`, `StatDao`.
`StatDao` is an **abstract class rather than an interface** so `upsertCareerStats` can do a
read-modify-write inside a single `@Transaction`.

### Repositories (`db/repositories/`)

| Repository | Responsibility |
|---|---|
| `PlayerRepository` | Player reads. |
| `BattleRepository` | Battle creation with participants, guest/QuickPlay bootstrapping (`ensureGuestEntitiesExist`, `getQuickPlayBattleId`). |
| `GameRepository` | Game CRUD, mark finished, store history JSON, cleanup of abandoned games. |
| `MomentRepository` | Moment reads/writes. |
| `StatRepository` | Persists leg stats, folds X01 legs into career stats, exposes observable flows for the stats screen (the trend chart only reads X01 legs). |
| `SettingsRepository` | SharedPreferences-backed defaults (game mode, starting score, legs, doubleOut, masterIn, cutThroat, starting player, sound, suggestions, location tracking). |
| `DartsExportRepository` | Builds/consumes the full transferable data graph (players, battles, participations, games, moments, stats **plus base64 media attachments**); GZIP + Base64 encoding; separate QR path that drops attachments to keep the payload small. On import it **remaps every primary key** (insert with `id = 0`, translate child references through old→new maps) inside a single Room transaction, because the payload carries the sender's ids. |

`dto/PlayerExportPayload.kt` — the wire format (`PlayerExportPayload`, `MomentAttachment`).

### DI modules (`di/`)
`DatabaseModule` provides the database + every DAO; `LocationModule` provides `FusedLocationProviderClient`;
`CoroutinesModule` provides the `@ApplicationScope` `CoroutineScope` for work that must outlive a screen.

---

## 5. Game engine — `engine/` (pure Kotlin, fully unit tested)

| File | Contents |
|---|---|
| `DartThrow.kt` | `Multiplier`, `BoardColor` and `DartThrow` (value + multiplier) with `score()`, `isDouble()`, `isTriple()`, `isMiss()`, `getColor()`, display helpers. Bull is value 25: inner bull = `DartThrow(25, DOUBLE)` (counts as a double), outer bull = `DartThrow(25, SINGLE)`. |
| `Turn.kt` | Up to three darts; `totalScore()`, per-number/double/triple scoring for Halve It, `Turn.padded()` fills unthrown darts with misses. |
| `GameMode.kt` | `X01` / `CRICKET` / `TACTICS` / `HALVE_IT` with the stored `typeKey` and `displayName`; `GameMode.fromType()` parses stored strings. |
| `GameState.kt`, `PlayerState*.kt` | The game model: `GameState<T>` (players, current player, leg, finished flags, completed-leg snapshot), `PlayerState` (player + legs won), `PlayerStateX01`, `PlayerStateCricket` (+ `CricketNumber`, per-leg marks and darts for MPR), `PlayerStateSimple` (Halve It). |
| `GameEngine.kt` | Abstract base: keeps `turnHistory`, `submitTurn()`, and **undo by replay** — pop last turn, `resetGame()`, re-apply all remaining turns. |
| `GameEngineX01.kt` | X01 rules: scoring, **bust** (below 0, or 1 with doubleOut), **doubleOut** checkout validation, **masterIn** (only applies until the player has opened), leg/match completion (first to `targetLegs`), per-leg stat accumulation (darts, total scored, checkout attempts/hits, highest checkout, 180/140+/100+), leg snapshot + reset. |
| `GameEngineCricket.kt` | Cricket rules: marks on 15–20 + bull, capped at 3, overflow scoring, **cut-throat** variant (overflow points are given to opponents who have not closed), win condition = all numbers closed *and* score comparison, per-leg board reset. The `boardNumbers` parameter selects the game: `CRICKET_NUMBERS` (15–20 + bull) or `TACTICS_NUMBERS` (10–20 + bull) — Tactics is the same engine, ViewModel and entry grid. Tracks per-leg closing marks (points-scoring hits are not counted) and darts, giving a correct MPR for every leg. |
| `GameEngineHalveIt.kt` | Halve It: 12 fixed rounds (20, double, 19, triple, 18, three colours, 17, exact target, 16, one colour, 15, bull); a round that scores nothing halves the score. The round-8 target is drawn once per leg and kept, so undo-by-replay reproduces the same game (the `Random` is injectable for tests). |
| `DartRecommendationEngine.kt` | Checkout finder: exhaustive DFS over all 62 targets up to 3 darts, only double/bull finishes accepted, then a heuristic ranking (`evaluate`: fewer darts ≫ preferred double ≫ triple routes). Also maps sectors to board angles for the AR overlay. |

---

## 6. ViewModels — `viewModel/`

### The game-play trio

| File | Role |
|---|---|
| `GameConfig.kt` | `GameSettings` (Game Settings form state), the `GameConfig` sealed hierarchy (`X01Config`, `CricketConfig`, `SimpleConfig`), `StartingPlayer.RANDOM` / `DEFAULT_ORDER`, and `GameOptions` (starting scores and leg counts offered in the UI). |
| `BaseGameViewModel.kt` | Abstract `BaseGameViewModel<P, E>`: everything the modes share — loading the game and players, the starting-player policy (random / specific / declared order), collecting the current visit's darts, commit, undo (re-opens the undone visit), turn history, moments, abandoning a game, leg-stat persistence and the `GameNavigationEvent` flow (`replay = 1`). Subclasses supply `createEngine`, `mapPlayer`, `toLegStats` and optional hooks. Also defines `GameNavigationEvent` and `TurnSummary`. This is the seam that lets one screen drive three rule sets. |
| `GameViewModelX01.kt` | Drives `GameEngineX01`: auto-commits on 3 darts / checkout / bust (same bust rules as the engine), bust preview, Score Input (`submitVisitTotal` turns a visit total into plausible darts, using a real checkout route when it finishes), 3-dart average, career stats, sounds via `SoundManager`. |
| `GameViewModelCricket.kt` | Drives `GameEngineCricket`. Exposes `cricketUiState` (mark grid + pending darts for the preview) for `CricketEntry`, delays the commit of a full visit by 300 ms (cancelled by undo), and stores per-leg MPR in the shared `average` column. |
| `GameViewModelHalveIt.kt` | Drives `GameEngineHalveIt`; shows the current round's task. Offers Board and Voice entry only (a visit total can't say which segments were hit). |

### UI state holders (`viewModel/states/`)
`GameDisplayState` (+ `PlayerDisplayState`, `TurnDisplayState`, `DartSlotState`, `StatRow`,
`CricketUiState`) and `TimelineEvent` — the pure-UI projections. The game model itself lives in `engine/`.

### The rest

| File | Role |
|---|---|
| `QuickPlayViewModel` | One-tap match: reuses/creates a guest `QuickPlayN` battle, creates the game, hands a `QuickMatch` (mode + rules from Settings) back to the nav graph. |
| `BattleViewModel` | Player selection, new player creation, battle creation **with duplicate-roster detection** (`saveBattle` → `onDuplicateFound`). |
| `GameCreationViewModel` | Per-battle game list + players, the `GameSettings` form state (seeded from `SettingsRepository`), and game creation including **GPS acquisition** (high-accuracy with 12 s timeout, `lastLocation` fallback, hard error if tracking is on but no fix). |
| `SettingsViewModel` | Mirrors every preference as a `StateFlow`, writes through on change. |
| `LegSummaryViewModel` / `MatchSummaryViewModel` / `BattleSummaryViewModel` | Aggregation at three granularities: one leg, one match, a whole battle (match wins → legs won → average tiebreak). The mode comes from `Game.type` via `GameMode.fromType`. |
| `PlayerStatsViewModel` | Career stats + per-leg X01 average trend as live flows, player switching/search. |
| `GameTimelineViewModel` / `MomentsGalleryViewModel` | Timeline: parses the game's turn history and interleaves the moments (`buildTimeline`). Gallery: all photo moments. |
| `MapViewModel` | Reads `battleId` from the route via `SavedStateHandle.toRoute()`; loads all games or one battle's games. |
| `GameSharingViewModel` | Nearby advertising with a random `DARTS_xxxxxx` token, QR payload state, export to public Downloads (MediaStore), WhatsApp text share, FileProvider file share. |
| `GameImportViewModel` | Activity-scoped (owned by `MainActivity`): stages a payload from a `.darts` file URI or from a scanned QR token via Nearby discovery, then commits it on confirmation. Reacts to the typed `NearbyStatus`, so any failure or disconnect resets the scan. |

---

## 7. Screens — `ui/screens/`

| Screen | What it does |
|---|---|
| `HomeScreen` | Landing menu: primary "start game" action + tiles to battles, moments, players, stats, map, settings. |
| `QuickPlaySettingsScreen` | Player count (2–4) + X01 / Cricket / Halve It, then straight into a match. |
| `BattlesScreen` | List of battles, create new. |
| `PlayersScreen` | Player CRUD, avatar capture/pick (`saveBitmapToInternalStorage` / `saveUriToInternalStorage`), doubles as multi-select roster picker for a new battle (duplicate-roster dialog). |
| `BattleLobbyScreen` | Battle lobby: previous games, links to match summary / timeline / battle summary, start new game. |
| `GameSettingsScreen` | Match configuration (type, starting score, legs, doubleOut, masterIn, cut-throat, starting player, location tracking) with runtime location-permission handling. |
| **`GameScreen`** | The scoring screen and the hub of the app: top bar, player cards (row for ≤2, auto-scrolling `LazyRow` for 3–4), dart-slot bar with SUBMIT/BUST, animated swap between entry methods, entry-method bar, plus overlays for AR recommendation, turn history and in-game settings, and a confirm-exit `BackHandler`. |
| `LegSummaryScreen` / `MatchSummaryScreen` / `BattleSummaryScreen` | Per-leg, per-match and per-battle result tables. |
| `TurnHistoryScreen` | Live turn log (slide-up overlay in `GameScreen`). |
| `GameTimelineScreen` | Post-match zig-zag "game map" of turns and moments from `GameTimelineViewModel`; renders photos (Coil), plays audio (`MediaPlayer`), shows emoji. |
| `MomentScreen` | Capture tab bar: photo (camera → internal storage), ≤5 s audio (`MediaRecorder`, auto-stop; a too-short or failed recording is discarded), emoji grid, close button. |
| `MomentsGalleryScreen` | All captured moments. |
| `StatisticsOverviewScreen` | Career dashboard: KPI cards (matches, win rate, 3-dart avg, highest checkout, checkout %), **hand-drawn Canvas trend chart** with gridlines/labels/gradient fill, scoring distribution bars, detail rows, player search dropdown. |
| `MapScreen` | Dark-styled Google Map, one marker per located game, colour keyed to battle id, info card on selection. |
| `SettingsScreen` | Global defaults, entry point to import. |
| `GameSharingScreen` | Share a player's history: QR code generation (ZXing), Nearby advertising, `.darts` download, WhatsApp/file share. |
| `GameImportScreen` | Import UI: QR camera scanner (`QrCameraScanner`) or staged `.darts` file, confirm/cancel. |

### Score-entry subsystem — `ui/screens/score_entry/`

| File | What it does |
|---|---|
| `EntryMethod.kt` | Sealed class of the five methods (Board, Score, Voice, Camera, Cricket), plus `methodIcon()`. `supportedEntryMethods` on the ViewModel decides which appear — X01 offers four, Cricket and Halve It two. (Camera opens moment capture.) |
| `BoardButtonsEntry.kt` | Default entry: number grid + specials + undo. |
| `EntryControls.kt` | `DartProgressDots` and `MultiplierSelector`, shared by the board and cricket panels. |
| `EntryMethodBar.kt` | Bottom bar for switching entry methods. |
| `ScoreInputEntry.kt` | Whole-visit total (0–180), validated. |
| `CricketEntry.kt` | Cricket mark grid with `CricketMarkCanvas` (drawn `/`, `X`, `⊗` marks) and a live preview of the pending darts. |
| `VoiceEntry.kt` | Mic UI with pulse animation, live transcript/feedback, command reference; delegates to `VoiceInputManager`. |
| `CameraArRecommendationScreen.kt` | Full-screen camera preview with a drawn dartboard overlay highlighting the recommended checkout route from `DartRecommendationEngine`. The camera is bound only while the overlay is shown. |

---

## 8. Supporting utilities

| File | Role |
|---|---|
| `utils/CommandParser.kt` | Voice command parser: control words (undo/submit), miss, bull variants, multiplier prefixes, number words **and a Levenshtein-similarity fuzzy matcher with an "accent dictionary"** so mispronunciations still resolve. 68 unit tests. |
| `utils/VoiceInputManager.kt` | `VoiceInputManager`: wraps `SpeechRecognizer`, auto-restarts listening, exposes `VoiceUiState`, feeds recognised candidates to `CommandParser`. |
| `utils/SoundManager.kt` | Singleton `MediaPlayer` wrapper; resolves `raw` resources by name (`an_<score>`, `gsm`, `game_on`) and silently skips missing files. |
| `utils/DateFormat.kt`, `MediaFiles.kt`, `ImageStorage.kt` | Date formatting for stored dates, media path resolution, avatar image saving (off the main thread). |
| `network/NearbyManager.kt` | Nearby Connections: advertise under the QR token as endpoint name; the discoverer only connects to the endpoint whose name equals the scanned token, then receives the byte payload. Reports a typed `NearbyStatus` (info / failed / disconnected / payload received), including connection and send failures. |

---

## 9. Tests — `app/src/test/`

| Test class | Tests | Focus |
|---|---:|---|
| `engine/GameEngineX01Test` | 39 | Scoring, bust, doubleOut, masterIn, leg/match completion, milestones, undo, multi-player, checkout-attempt tracking. |
| `engine/DartThrowTest` | 31 | Score/double/triple/miss semantics (incl. bull rules) and display strings. |
| `engine/DartRecommendationEngineTest` | 23 | Known checkouts (40→D20, 50→bull, 170, 167…), ranking rules, impossible scores. |
| `engine/GameEngineCricketTest` | 21 | Marks, caps, overflow, cut-throat distribution, leg reset, per-leg MPR, undo. |
| `engine/GameEngineHalveItTest` | 4 | Target stable across undo, halving, colour rounds. |
| `engine/TurnTest` | 7 | Turn totals. |
| `engine/GameStateTest`, `PlayerStateX01Test`, `PlayerStateCricketTest` | 34 | Model defaults, copies, invariants. |
| `utils/CommandParserTest` | 68 | Every command family plus fuzzy/accent cases. |
| `db/repositories/StatRepositoryTest` | 9 | DAO delegation and career-stat accumulation (MockK). |
| `viewModel/BattleViewModelTest` | 10 | Selection/name state. |
| `viewModel/states/GameDisplayStateTest` | 12 | Display-state defaults. |
| `viewModel/GameSettingsTest` | 5 | Settings defaults. |
| `ExampleUnitTest` | 1 | Project template. |
| **Total** | **264** | |

`androidTest/ExampleInstrumentedTest.kt` and `test/ExampleUnitTest.kt` are the unmodified project
templates.

---

## 10. Known gaps, quirks and honest talking points

Worth knowing before someone else finds them:

1. **Google Maps API key is hard-coded in `AndroidManifest.xml`** and committed to the repository.
   The clean fix is a `manifestPlaceholders` entry read from the (git-ignored) `local.properties`;
   the key should also be restricted to this app's package + signing certificate in the Cloud console.
2. **`fallbackToDestructiveMigration()`** means every schema change wipes user data. Fine for a
   student project — say so explicitly rather than being asked.
3. **`DartsDatabase` has both a hand-rolled singleton and a Hilt `@Singleton` provider.** Only the
   Hilt path is used by the app; `getDatabase()` is what it calls.
4. **Cricket stores MPR in the `average` column** of `PlayerLegStats`; the summaries read the mode
   from `Game.type` to know how to interpret it.
5. **`CommandParser` "100" fuzzy-matches to 10** (covered by a named test).
6. **Nearby sessions are single-shot per service id.** `startDiscovery` stops any previous session
   first and stops scanning once the target endpoint is found, and `GameImportViewModel` ignores a
   repeated scan of the same token. Without those guards Nearby returns
   `STATUS_ALREADY_DISCOVERED (8002)`, which is what the ML Kit analyzer used to trigger by
   delivering the same QR code on every camera frame.
7. **Nearby payload size is untested at scale.** `startNearbyAdvertising` sends the export **with**
   base64 photo/audio attachments as a single `Payload.fromBytes` (capped at
   `ConnectionsClient.MAX_BYTES_DATA_SIZE`). Send failures are now reported, but a large history
   will hit the cap; `Payload.fromStream` is the documented route for large transfers.
8. **Career stats are only imported for players the import creates.** If a username already exists
   locally, the local totals are kept — both devices recorded the same matches, so adding or
   overwriting them would corrupt the numbers. Player identity across devices is matched by
   username, so two different people sharing a username merge into one profile.
9. **Gson does not apply Kotlin default values for absent JSON fields.** A `.darts` file produced
   before `attachments`/`careerStats` existed deserialises those lists as `null`, and `importPayload`
   will NPE on them (reported as "Export payload is missing required sections"). Only relevant if
   you test with an old export file.
10. **Legs are "first to N"**, and the in-game title reads `LEG x · FIRST TO N`.
11. **Score Input converts a visit total into three plausible darts** (via the checkout engine when it
    finishes), so double-out and master-in still work, but per-dart stats for those visits are
    approximations.

## 11. Likely defense questions → where to point

| Question | Answer / file |
|---|---|
| "Show me your architecture." | §2 diagram; `GameScreen` → `BaseGameViewModel` → `GameEngineX01` → `StatRepository` → `StatDao`. |
| "How do you support three game types on one screen?" | Abstract `BaseGameViewModel<P, E>` (`viewModel/BaseGameViewModel.kt`) + `GameConfig` sealed hierarchy (`viewModel/GameConfig.kt`); `NavGraph` chooses the implementation. |
| "Why is the engine a separate class?" | Testability — no Android types, 159 tests; see `engine/` and §9. |
| "How does undo work?" | `GameEngine.undoTurn()`: drop last turn, reset, replay. Simple and provably consistent; cost is O(turns). |
| "Where are the rules of X01?" | `GameEngineX01.processTurn` — the `when` block covers exact checkout, bust, and normal score. |
| "How is data persisted?" | Room entities + DAOs (§4); leg stats written once per leg, career stats upserted in a transaction (`StatDao.upsertCareerStats`). |
| "How does sharing work?" | QR code carries only a random token; the actual data goes over Nearby Connections after the discoverer matches that token (`network/NearbyManager.kt`, `GameSharingViewModel`, `GameImportViewModel`). Alternative channel: gzip+Base64 `.darts` file via FileProvider / MediaStore. |
| "How do you handle permissions?" | Nearby cluster requested up-front in `MainActivity` with version gating; camera/mic requested at point of use in `MomentScreen`; location via Accompanist permissions in `GameSettingsScreen`. |
| "What is the recommendation engine?" | DFS over all targets, double-only finishes, heuristic ranking (`DartRecommendationEngine.evaluate`), rendered as an AR overlay in `CameraArRecommendationScreen.kt`. |
| "Any custom drawing?" | Yes — trend chart (`StatisticsOverviewScreen.AverageTrendChart`), cricket marks (`CricketMarkCanvas`), timeline curves (`TimelineNodeRow`), dartboard overlay (`CameraArRecommendationScreen`). |
| "What would you improve?" | §10 — proper Room migrations, API key out of VCS, streamed Nearby transfers, add instrumented UI tests. |
