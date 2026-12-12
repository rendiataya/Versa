# Versa — agent guide

This file is the shared context for any AI assistant (Claude, Gemini, Codex, Copilot…) working on
this repository. `CLAUDE.md` and `GEMINI.md` point here. Read it fully before changing anything.

---

## 1. What this project is

**Versa** is an Android music player for YouTube Music: dark, glassy UI, word-by-word karaoke
lyrics, a floating "Lyric Orbit" around the front camera, a monthly recap ("Versa Pulse"),
playlist imports and an in-app updater.

- It is a **fork of [Metrolist](https://github.com/MetrolistGroup/Metrolist)** (GPL-3.0), heavily
  redesigned. Package names (`com.metrolist.*`), module names and many internal identifiers are
  still Metrolist's — that is intentional and invisible to users. Do not mass-rename them.
- **License: GPL-3.0.** Metrolist credits must stay: `LICENSE`, the README "Credits" section and the
  in-app *Profile → About Versa → Built on Metrolist* page.
- **Owner:** Rendi (GitHub `rendiataya`). Public repo: https://github.com/rendiataya/Versa
- **App id:** `com.versa.music` (debug builds: `com.versa.music.debug`). Never change it again.
- **Platform focus:** Android only. The repo still contains Metrolist's desktop/iOS code; it is
  not built or maintained for Versa.

## 2. Working with the owner

- The owner writes in **Indonesian (often casual)**. Reply in Indonesian unless asked otherwise.
  Keep replies short and concrete; the owner likes "caveman"-style brevity when asked.
- **Commits:** after each finished task, commit and push straight away (the owner asked for this).
  - Work on local branch `versa-release`, push with `git push origin versa-release:main`.
  - Author is the owner (`git config user.name` is already set). **Never add any AI as author or
    co-author** — no `Co-Authored-By: Claude/Gemini/…` trailers, no "Generated with" lines.
  - Short factual commit subjects in English, e.g. `Statistics in Versa style: …`.
- **Builds are slow (15–40 min) and the laptop has ~7 GB RAM.** Only build when the owner asks, or
  ask first ("Build sekarang?"). Never edit source files while a Gradle build is running — it has
  corrupted build caches before.
- **Share links:** `VersaLinks` / `ShareUrls` give `https://versa.rendiataya.my.id/s/?v=ID` and `/p/?list=ID` (custom domain on GitHub Pages, `docs/CNAME`; old `rendiataya.github.io/Versa/...` links still map).
  Pages: Versa repo, branch main, folder `/docs` (`docs/s`, `docs/p`, `docs/index.html`, `.nojekyll`).
  The page hands off to the app via intent://; the app maps them in `versaLinkToYouTube` (MetrolistApp).
- **Version:** do not bump `appVersion`/`versionCode` until the owner says the next release is
  ready. The next release is planned as one large update (not 1.0.1 yet).
- **Designs first:** for new screens the usual flow is: make 3 options as an HTML mock → render a
  PNG → send it → the owner picks (e.g. "pakai C") → implement exactly that.
- No emoji in app UI; use the Versa line icons (section 5).
- Never type, store or echo the owner's passwords. Release signing reads `keystore.properties`.

## 3. Repository layout

```
C:\dev\metrolist                      ← the working repo (path has no spaces; KSP breaks with spaces)
├─ androidApp/                        ← Android app (Compose UI, services, navigation)
│  └─ src/main/kotlin/com/metrolist/android/
│     ├─ ui/MetrolistApp.kt           ← app shell, navigation entries (Screen.*), top bar, sheets
│     ├─ ui/screens/Versa*.kt         ← Versa screens (Home hero, album, playlist, artist, history,
│     │                                  browse, Profile "Kamu", Pulse, cover sheet, sign-in sheet,
│     │                                  error state, import progress card)
│     ├─ ui/screens/settings/         ← settings, About (VersaAbout), Stats (VersaStats),
│     │                                  Integrations hub (VersaIntegrationsHub), SettingsSubScreen
│     ├─ playback/FloatingLyricsService.kt ← Lyric Orbit overlay (punch-hole island)
│     ├─ playlistimport/              ← import service + VersaImportProgress state
│     ├─ spotifyimport/               ← Spotify login/picker sheets, VersaSpotifyLaunch
│     └─ update/AppUpdateManager.kt   ← in-app updater (GitHub releases)
├─ shared/                            ← Kotlin Multiplatform: models, DB (Room), view models, shared UI
│  └─ src/commonMain/kotlin/com/metrolist/shared/
│     ├─ ui/player/VersaPlayerParts.kt ← Now Playing, lyrics (karaoke, scrolling), clock, dots
│     ├─ ui/player/PlayerScreen.kt     ← player host; wires Versa player + lyrics menu
│     ├─ ui/menu/VersaMediaMenu.kt     ← "⋯" song/album menu (clean list)
│     ├─ ui/icons/VersaLineIcons.kt    ← Versa icon family (see section 5)
│     ├─ ui/equalizer/MetroEqScreen.kt ← "Versa Prism" equalizer UI
│     ├─ ui/listentogether/ListenTogetherScreen.kt ← VersaLtLobby / VersaLtRoom at the end
│     ├─ ui/VersaText.kt               ← vt(en, id) bilingual helper
│     ├─ update/VersaRelease.kt        ← REPO = "rendiataya/Versa"
│     ├─ state/FloatingLyricsBridge.kt ← lyrics/position/controls handed to the Lyric Orbit
│     ├─ viewmodels/PlayerViewModel.kt ← playback + lyrics loading (loads lyrics on every song change)
│     ├─ db/daos/HistoryDao.kt         ← Versa stats queries (versaPlayTimeSince, …Between, counts)
│     └─ settings/Settings.kt          ← preferences (appLanguage default "en", floatingLyrics false,
│                                        preferWordSyncedLyrics true)
├─ docs/release/v1.0.0/               ← release artwork (PNG)
├─ docs/promo/                        ← promo/design renders (banners, icon sheets) — not shipped
└─ .github/workflows-metrolist-disabled/ ← Metrolist CI, intentionally disabled
```

Design mock sources (HTML) for earlier screens live in the owner's other folder
`C:\Users\Ren\Documents\Code\Personal Project\Music-App\design\` (other-screens.html, player, menus…).

## 4. Build, run, release

Environment (Windows, PowerShell):

```powershell
Set-Location C:\dev\metrolist
$env:JAVA_HOME="C:\Program Files\Microsoft\jdk-21.0.13.102-hotspot"
# Real SDK location (the Claude desktop app virtualizes AppData, so it is not in %LOCALAPPDATA%\Android\Sdk)
$env:ANDROID_HOME="C:\Users\Ren\AppData\Local\Packages\Claude_pzs8sxrjxfjjc\LocalCache\Local\Android\Sdk"
& "$env:USERPROFILE\.gradle\manual\gradle-9.8.2\bin\gradle.bat" :androidApp:assembleDebug --console=plain --no-parallel --max-workers=1 "-Pkotlin.compiler.execution.strategy=in-process" "-Dorg.gradle.jvmargs=-Xmx5g -XX:MaxMetaspaceSize=1g -XX:+UseParallelGC -Dfile.encoding=UTF-8"
```

- Debug APK → `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
- Release: same command with `:androidApp:assembleRelease`. Signing values come from env vars or
  the git-ignored `keystore.properties` (`storeFile`, `keyAlias`, `storePassword`, `keyPassword`).
  Keystore: `C:\Users\Ren\versa-release.jks`, alias `versa`. Release APK is R8-minified (~16 MB).
- Run builds in the background; a shared-module change takes ~15–20 min, androidApp-only ~6 min.
- Only build Android. Building desktop + Android together runs out of memory.
- `local.properties` holds `sdk.dir` (escaped Windows path). The SDK lives at
  `C:\Users\Ren\AppData\Local\Packages\Claude_pzs8sxrjxfjjc\LocalCache\Local\Android\Sdk` (inside the
  Claude app package cache — not the default `%LOCALAPPDATA%\Android\Sdk`). The owner's own
  PowerShell may not see it, so the assistant usually runs builds.
- **Publishing a release:** upload the signed APK to a GitHub release tagged `vX.Y.Z`, marked
  *latest*, not pre-release. Name the asset `Versa-X.Y.Z.apk` (no "v": the 1.0.0 updater only finds that name) and make the release-note download
  link match that exact name. The in-app updater reads `releases` of `rendiataya/Versa`, compares
  the tag to `versionName`, downloads the `.apk` asset and prompts to install.
- Git history: the original clone was shallow, so `main` on GitHub starts from one squashed
  "Versa 1.0.0" commit. Local branch `main` still has the old history; work on `versa-release`.

## 5. Versa design system

- **Colours:** background `#08080A`; text cream `#F4F3EE`; lilac accent `#C9B8FF`; glow `#E6DEFF`;
  cyan `#7FE3FF`/`#00C2FF`; purple `#7B2FF7`; pink `#FF3D7F` (danger `#FF6F8A`); success `#38EF7D`;
  gold `#FFD200`. Secondary text = cream at 55% alpha.
- **Glass:** white 5–8% fill + 1 dp white 11–16% border (or vertical gradient white 30%→5%),
  corner radius 20–30 dp. Radial colour glows in the background of each screen.
- **Type:** Plus Jakarta Sans. Big titles ExtraBold with a trailing period ("Riwayat.", "Stats."),
  often a second line in lilac italic. Section captions = 11 sp bold, 1.5–1.8 sp letter spacing,
  UPPERCASE, cream 55%.
- **Buttons:** primary = cream pill with dark text; secondary = glass circle (`VersaGlassCircle`)
  or glass pill; toggles = `VersaSwitch` (lilac).
- **Icons:** `VersaLineIcons` — one family, 24-grid, 1.75 rounded stroke; "filled" variants fill
  closed shapes for selected/active states. They are wired centrally into
  `MetrolistIconsFilled/Outlined/Rounded`, so `MetrolistIcons.X` already returns the Versa icon for
  the ~28 mapped names (Home, Search, LibraryMusic, Person, PlayArrow, Pause, SkipNext/Previous,
  Shuffle, Repeat(One), Favorite(Border), MoreHoriz/Vert, Download, Lyrics, Settings, History, Mic,
  Close, Add, Check, ChevronRight, KeyboardArrowDown, Delete, Share, Lock). Add new icons there.
  Brand logos: `MetrolistIconsBrand.Youtube/Spotify/Discord/LastFm`.
- **Text & language:** Versa UI text is written inline with `vt("English", "Indonesia")`
  (`com.metrolist.shared.ui.vt`). App language is English by default; the setting offers only
  English and Bahasa Indonesia. (Upstream Metrolist strings still use `stringResource`.)
- **Motion:** spring presses via `VersaPressable`; lyric motion in VersaPlayerParts.

## 6. Feature map (what exists now)

| Area | Status | Where |
|---|---|---|
| Home (Fusion hero, shelves, orb button: tap = shuffle, hold = identify) | done | `VersaHomeHero.kt`, `HomeScreen.kt` |
| Player (vinyl sleeve, glowing lyric window, wave seek bar, up-next card) | done | `VersaPlayerParts.kt` |
| Karaoke lyrics: per-word fill (draw phase), smooth line glide, tap-to-seek, interlude dots, 2nd vocalist cyan, syllables joined, CJK/Thai per character | done | `VersaPlayerParts.kt` (`VersaKaraokeLine`, `versaWordTimes`, `rememberSmoothClock`) |
| Lyric provider picker inside the player (lyrics mode, top-right) | done | `PlayerScreen.kt` (`showLyricsMenu`) |
| Lyric Orbit (floating lyrics around punch-hole, split left/right, word-timed fill, hides in landscape, off by default) | done | `FloatingLyricsService.kt` |
| Song "⋯" menu (clean list) + all bottom sheets dark glass | done | `VersaMediaMenu.kt`, `BottomSheetMenu.kt` |
| Album / Playlist / Artist / History / Mood&Genre / Queue / Recognition | done | `Versa*.kt` |
| Playlist: multi-select, drag reorder, search, custom cover (4-song collage or gallery, saved on device) | done | `VersaPlaylist.kt`, `VersaCoverSheet.kt`, `PlaylistScreen.kt` |
| Profile tab ("Kamu"→"Profile"): stats tiles, Pulse card, YT/Spotify/Integrations/Versa Prism rows | done | `VersaYouScreen.kt` |
| Sign-in sheet from the Home avatar (signed out) | done | `VersaSignInSheet.kt` |
| Versa Pulse monthly recap (story cards; shows 7 days before month end → 7th of next month) | done | `VersaPulse.kt` |
| Statistics (time, daily chart, calendar, hour/weekday, habits, listening type, tops) | done | `VersaStats.kt` |
| Versa Prism (equalizer) | done | `MetroEqScreen.kt` |
| Listen Together (lobby A + room C with up-next queue; no chat exists) | done | `ListenTogetherScreen.kt` |
| Integrations hub (Discord, Last.fm, ListenBrainz) | done | `VersaIntegrationsHub.kt`, `IntegrationsScreen.kt` |
| Import & Backup in Versa style, Spotify picker, bottom import card (folds to pill, cancel) | done | `SettingsSubScreen.kt`, `VersaImportProgressCard.kt` |
| Settings & About in Versa style | done | `SharedSettingsScreen.kt`, `VersaAbout.kt` |
| In-app updater → `rendiataya/Versa` | done | `AppUpdateManager.kt`, `VersaRelease.kt` |

## 7. Progress & status (keep this section updated)

- **v1.0.0 released** on GitHub (signed release APK `Versa-v1.0.0.apk`).
- **v2.0.0 released** on GitHub (latest, `Versa-2.0.0.apk`, versionCode 2, same signing key). Notes: `docs/release/v2.0.0/NOTES.md`.
- **v2.1.0** (versionCode 3, `Versa-2.1.0.apk`): per-syllable fill, furigana on active line, smooth seek fill, Versa Discord app id 1580546359847555074. Notes: `docs/release/v2.1.0/NOTES.md`.
- **v2.1.1 released** (versionCode 4, `Versa-2.1.1.apk`): share links on versa.rendiataya.my.id.
- **v2.1.2 released** (latest, versionCode 5, `Versa-2.1.2.apk`): word fill only with real word timings (`versaTimingReliable`), else the whole line lights up on time.
- **Since v1.0.0 (all committed and pushed, NOT yet built or tested on a phone):**
  Versa Prism EQ, Versa line icons app-wide, Home avatar sign-in sheet, Listen Together redesign,
  full Statistics, Integrations hub, lyric provider picker in the player (Lyrics sources page
  removed from Settings and Profile), CJK/Thai per-character karaoke, word-timed Lyric Orbit fill,
  import card redesign, Pulse 7-day window, cover saving fix, leftover translations, player "⋯" menu
  rebuilt as design B+ (round action buttons incl. Download, Sound card with volume/EQ/speed/sleep timer,
  captions + dividers, all Versa line icons via `VersaIcons`), one `VersaSlider` style for every slider
  (seek bar excluded). Lyric sync: the lyric clock reads the real player position every frame
  (player + Lyric Orbit), word timings are clipped instead of compressed, KuGou fetches KRC
  (per-character timing, decoded in `KrcDecoder.kt`, inflate via expect/actual) before LRC. Versa line icons
  for Profile and all Settings (neutral glass circles, `VersaSettingsIcons`, ~35 more MetrolistIcons
  mapped); Versa Prism from Profile now backs out to Profile. Vocal sync (experimental,
  Settings → Lyrics): `VersaVocalMeter` rates played PCM for singing voice (hooked in
  `AudioPlayoutTracker`), auto-corrects the lyric offset from vocal onsets and paces line-synced
  fills by detected singing (`VersaVocal`, `rememberVocalPacedClock`). Duets: every lyric line is
  placed by singer from the start (lead left, second right, group/both centred in a lilac+cyan blend,
  `VersaVoice`). Lyrics menu (fullscreen, top-right) in Versa design A: Sources/Refetch/Edit/Copy circles,
  Display card (translation + romanize switches), Timing card (offset slider + vocal sync). Romanization
  and translation show small under each Versa lyric line (`VersaLyricExtras`); translation falls back
  to keyless Google Translate. Japanese kanji always get a small katakana reading above them
  (`VersaFurigana` -> `LyricsEntry.rubies`). This last batch is not compiled yet. Lyric Orbit uses
  the player's exact lyric clock (`FloatingLyricsBridge.lyricClock()`: live position + auto/user offset)
  and the singing-paced fill; its left/right split is measured so no word is clipped away.
  Lyric share (design A "Aurora", 3:4): long-press a line in fullscreen lyrics or tap Share in the lyrics
  menu, pick one connected block (others dim), Share draws the card (`VersaLyricCard`, androidApp/share)
  and opens the Android share sheet with image + Versa link. Screen stays on in player/lyrics.
  → Debug build succeeded on 2026-12-04 (all of the above compiles). **Next step:** device-test.
- Next release = one big update (owner's call when). Bump `appVersion`/`versionCode` then.

## 8. Known gaps / TODO

- Lyrics with only line timing are estimated per word; perfect sync needs word-synced providers.
- Statistics cannot show skip rate or "% from downloads" (not recorded); no "vs last month" yet.
- ListenBrainz has no brand logo in the app (uses a generic icon).
- Still pointing at Metrolist services: Listen Together server/links (`metrolist.cc`), privacy URL,
  Telegram link, Last.fm API keys, Discord app id. Replace before wide distribution.
- Home-screen widgets and notifications are still Metrolist-styled.
- Pop-up "update available" dialog is the stock dialog (not Versa-styled yet).
- YouTube Music login uses Google's web sign-in (WebView); true OAuth account picker is not viable.

## 9. Gotchas

- Many Kotlin files use CRLF line endings; when scripting edits, handle `\r?\n`.
- In design mocks (HTML), never name a JS variable `top` (clashes with `window.top`).
- Render mocks with headless Edge: `C:\Program Files (x86)\Microsoft\EdgeCore\<ver>\msedge.exe --headless=new --screenshot=… file:///…`.
- `java.util` is shadowed inside `android {}` in `build.gradle.kts`; avoid `java.util.Properties` there.
- The Gradle configuration cache sometimes breaks after edits during a build; delete
  `shared/build/generated/ksp` or rerun if you see "Expected jar file but found …/classes".
- Lyric copy: never paste real song lyrics into code, docs or marketing assets.
