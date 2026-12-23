# Kadan — Test Harness

Infra tes (2026-12-23). Bukan fitur, bukan rilis: tidak ada perubahan
perilaku app, tidak ada bump versi.

## Yang ada

| Lapis | Di mana | Isi |
|---|---|---|
| Unit test | `app/src/test/.../TaskTextParserTest.kt` | Parser teks tugas (murni Kotlin, tanpa emulator) |
| Screenshot Robolectric | `app/src/test/.../ScreenshotTest.kt` | Render Home (light/dark) + Knote di JVM, PNG ke `app/build/screenshots/` |
| Emulator CI | `.github/workflows/test-harness.yml` job `emulator` + `.github/scripts/emulator-screenshot.sh` | Build APK, install + launch di emulator API 34, screenshot onboarding/home/Knote |

## CI

Workflow **Test Harness** jalan tiap push/PR ke `main` dan bisa
dijalankan manual (workflow_dispatch). Artefak per run:

- `robolectric-screenshots` — `home-light.png`, `home-dark.png`, `knote-list.png`
- `emulator-screenshots` — `01-launch.png`, `02-home.png`, `03-knote.png` (best-effort)
- `unit-test-reports` — laporan JUnit

## Lokal

Butuh JDK 17 + Android SDK 34 + Gradle 8.7 (repo tidak commit wrapper jar):

```bash
gradle testDebugUnitTest   # unit + screenshot Robolectric
ls app/build/screenshots/
```

## Batas jujur

- Screenshot Robolectric **bukan** golden/pixel-diff: tidak ada baseline
  yang dibandingkan, jadi perubahan visual tidak menggagalkan CI.
  Fungsinya bukti visual per push + jaring crash-render.
- Data screenshot contoh tetap (fake DAO), bukan database asli.
- Tap emulator berbasis teks uiautomator dan best-effort; yang wajib
  lolos cuma install + launch + app di foreground.
- Belum ada instrumented test (`connectedDebugAndroidTest`) — varian
  debug Kadan sengaja `isDebuggable = false` + R8, jadi instrumentation
  target-nya tidak cocok tanpa keputusan terpisah.
