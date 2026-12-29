# Session B — Architecture & Runtime Map

- **Entry Points:** `SelfCareHeroApp.kt` (60L — build identity log, `LocalCrashReporter`, DEBUG `StrictMode`), `MainActivity.kt` (1,806L — Compose NavHost, 15 routes, 2 `BackHandler`s, safe deep links), `alarms/AlarmReceiver.kt`, `alarms/BootReceiver.kt`, `alarms/AlarmRingingService.kt`, `alarms/HardAlarmActivity.kt`, `widget/SelfCareHeroWidgetProvider.kt`.
- **UI Layer (`ui/`):** `ui/theme/` (`4` files), `ui/components/` (`21` files), `ui/screens/` (`62` `.kt` files recursively, incl. `studio/`). Note: `SanctuaryViewModel.kt` is **`4,847` lines** (`221,556` B — giant ViewModel hotspot split across companion extensions such as `SanctuaryViewModelTimeBlocking.kt`, `SanctuaryViewModelPlugins.kt`, `SanctuaryViewModelToolkit.kt`).
- **Domain Layer (`domain/`):** `98` Kotlin files (pure engines for Home, Plan, Learn, Vault, You, CrossSpace, AI Gateway, Backup, PIN, Plugins).
- **Data Layer (`data/`):** `9` files; `SanctuaryRepository.kt` (886L) wraps Room v5 (`13` tables, `0` FKs, hash `09205b0892ad3aba1e7b7ea51d981e92`), `SettingsDataStore`, `AndroidKeystoreJournalCipher`, and an LRU encrypted journal cache (`LinkedHashMap`).
- **Alarms (`alarms/`):** `12` files; `DeviceProtectedAlarmStore.kt` preserves atomic primary-read safeguard; `AlarmKlaxonPlayer.kt` runs `MediaPlayer` + `AudioFocus` + `ToneGenerator` on a dedicated `HandlerThread`.
- **Plugins (`plugins/`):** `12` files; zero WebView/JS/reflection/network execution verified in static scan.
- **Import/Export (`importexport/`):** `1` file (`BackupSafManager.kt`, SAF encrypted backup + validated ringtone audio).
- **Widget (`widget/`):** `1` file (`SelfCareHeroWidgetProvider.kt`, exported in `AndroidManifest.xml:116`).
- **Static Quality Verification:** `0` `GlobalScope`, `0` `runBlocking`, `0` `Thread.sleep`, `0` empty `catch {}`, `0` raw `WebView` instances in `main`.
