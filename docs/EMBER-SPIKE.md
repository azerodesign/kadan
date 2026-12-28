# Kadan Ember spike (historical, removed)

> **Status: removed in v3.2.3-snapshot.3.** The React Native surface,
> the `ember/` TypeScript sources, `index.js`, `package.json`,
> `package-lock.json`, `metro.config.js`, `babel.config.js`,
> `react-native.config.js`, `tsconfig.json`, and the RN Gradle plugin
> have all been deleted. The notes below are kept as a record of what
> was tried and measured. Nothing here describes the current build.

# Kadan Ember Android integration spike

Branch: `experiment/kadan-ember-rn`. Scope: [migration phase 1](../MIGRATION.md#1-prove-release-host-coexistence). Visual authority: [DESIGN.md](../DESIGN.md). The experimental UI opened from **Pengaturan → Pratinjau Kadan Ember**; that entry point no longer exists.

## Host and data contract

- The private `EmberTasksActivity` starts a Fabric surface through the ReactHost built into `KadanApplication`. RN initialization is deferred to the first visit. The bundled JS uses Hermes and dev-server support is disabled. Native Back returns to the Compose activity. Startup or host errors return to Compose, and React render errors offer a back action.
- `KadanTasks.getSnapshot()` is a Codegen TurboModule contract declared in [NativeKadanTasks.ts](../ember/specs/NativeKadanTasks.ts). The Kotlin adapter reads the existing Room singleton via the existing `TaskRepository.getAll()` query. It maps IDs to decimal strings, presents local dates and times with WIB, and returns rows and counts together from one snapshot. Missing explicit times remain null to match the task list. There are no write methods, secondary storage, or JS alarm callbacks.
- The first implementation loads a whole snapshot on entry, app activation, or manual refresh. `FlatList` virtualizes rendering. A long-running SQL query or a large bridge payload still needs profiling. Native paging and live invalidation can follow if measurements warrant them. Sort order is owned by the existing DAO.
- Ember tokens include dark and provisional light palettes. The focused card uses static, clipped radial layers in dark mode, one area of illumination, and opaque foreground text. Press feedback runs on the native animation driver and is suppressed if either Kadan's setting or React Native's system accessibility state requests reduced motion.

## Build and sign

React Native 0.89.1, React 19.3, Node 22.13+ or 24.3+, Gradle 9.4.1, AGP 9.2.1, Kotlin 2.3.21, SDK 37.0, NDK 28.2.13676358, and CMake. Use JDK 17 for the app toolchain. The app retains Java 17 bytecode. `minSdk` 26 and `targetSdk` 34 are unchanged. The root checkout intentionally hosts both npm and Gradle, with no monorepo relocation. Existing CI workflow setup describes the Compose baseline and has not been converted into a distribution path for this branch.

```sh
npm ci
npm run typecheck
gradle :app:assembleDebug :app:testDebugUnitTest
```

Without the owner's stable signing inputs, `assembleDebug` is suitable for a clean installation or upgrading a test build signed with the same local debug key. To test an upgrade from the official v2.2.3 APK, use the existing stable signing configuration, verify both APKs with `apksigner verify --print-certs`, and confirm the signer matches before `adb install -r`. The spike retains application ID `com.azerostudio.kadan`, Room v7, and manifest component names for existing features, with version code 64 for the upgrade scenario. Use a dedicated test device with seeded test data.

## Verification and rollback

| Gate | Evidence to collect |
| --- | --- |
| Offline UI and navigation | Install the bundle with no Metro, open the preview, compare rows and sort order to Compose, filter, background and resume, rotate, and back out. Exercise a build with an unavailable JS bundle and confirm Compose remains usable. |
| Signed upgrade | Seed tasks with and without explicit times, recurring tasks, notes and attachments, categories, settings, and widget placements in the signed baseline. Upgrade without uninstalling, compare records and settings, and exercise existing pending intents. |
| Native regression | Test due reminders, snooze and complete from notification and widget, recurring completion and streaks, boot recovery, permission-denied and lock-screen delivery, Focus pause/resume/end and blocking, and deep links with the RN preview both open and closed. |
| Accessible rendering | Verify TalkBack reading order and selected state, 48 dp controls, large fonts, Android insets, reduced motion in both settings, and contrast across rendered colors in both themes. |
| Performance | Compare the same device, OS, fixture data, refresh rate, and ABI. Sample at least ten cold launches using `adb shell am start -S -W -n com.azerostudio.kadan/.MainActivity` and record median and tail latency. Measure warm preview entry separately. Use `dumpsys meminfo` total PSS after settling in Compose and in the preview, and capture a consistent scroll/filter interaction with Perfetto frame timelines. Compare APK byte sizes and ABI contents. |

Targets for owner review are 60 FPS interaction on the reference device, no more than 20% cold-start regression, and no more than 80 MB additional active memory. Browser visual fixtures and bundle generation cannot establish Android runtime performance.

| Measurement | v2.2.3 baseline | Ember spike |
| --- | ---: | ---: |
| APK bytes | 2,731,131 | 119,223,553 |
| Cold start, active PSS, interaction FPS | Pending supported-device measurement | Pending supported-device measurement |

The spike APK is the minified debug build with four ABIs. It adds 116,492,422 bytes. Native library entries account for 114,258,488 bytes, including 32,032,424 bytes for arm64-v8a. The bundled Hermes bytecode is 934,900 bytes before ZIP compression. Measure an arm64-only, release-equivalent artifact before choosing any distribution strategy. The locally built APK uses the Android debug signer, which differs from the official release signer. Signed upgrade and data preservation remain open gates.

### Checks completed so far

- TypeScript type checking, Metro production bundle generation, Android Codegen, Kotlin compilation, and native compilation for the four configured ABIs completed.
- All 26 existing JVM tests passed after the Robolectric Android runtime was cached locally. The suite covers Chat, task parsing, the streak ledger, Compose launch, and Compose screenshots. The initial attempt stopped in nine Robolectric tests on a dependency TLS error.
- Browser renders of the same React components exercised both themes and the completed-task filter using fixture data. Android rendering, TalkBack, actual font scaling, and native reduced-motion behavior require separate verification.
- The calculated contrast for primary text at the maximum default Ember hotspot was 6.13:1. Other tested background/text pairs met 4.5:1, and the progress fill against its track met 3:1. These checks use token values and conservative alpha compositing, rather than device pixels.
- This cloud instance has no KVM acceleration or physical Android device. The software-only guest did not complete a usable first boot during verification. Android could see the baseline package after an install timeout, but could not resolve its declared launcher activity. No Android screen capture, Room integration smoke result, or comparable startup, frame, or memory measurement was obtained.
- The repository's Room data and native service source directories are unchanged. This source check does not establish signed in-place upgrade compatibility or background behavior on a device.

**Rollback:** Keep the Compose route as default and leave the preview unopened, or remove the optional settings entry in a recovery build. A signed upgrade can be reversed on test devices with a Compose-only recovery APK signed by the same key and with a higher version code. The recovery build should reuse Room v7 and be tested with the upgraded fixture data. Do not uninstall to roll back when testing data preservation.

**Next gate:** Verify build and signed upgrade, native parity, and the provisional device budgets before approving another route or any RN write commands. Production publication and merging into main are outside this spike.

## 3.0 continuation

The Android Ember entry now provides Home, Tasks, and a day-grouped Calendar. It uses the existing Room query for task rows and returns to the native task editor, capture, Focus, Knote, Chat, or Settings through an activity result. Those flows still use Compose. Keep notification and widget entry points on MainActivity. The Compose fallback now uses a warm Ember palette and a restrained luminous next-reminder card adapted from Jcode’s recovered branch.

Swap the Android wordmark and splash mascot through the drawable aliases in `app/src/main/res/values/ember_brand.xml`. The launcher icon and character variants continue to use the existing Android assets.

The signed-candidate workflow adapts Jcode’s signing setup to the React Native toolchain. It uses the existing Actions secrets, verifies the official v2.2.3 certificate and the 3.0.0 package identity, and uploads an Actions artifact. It has no publishing step. A matching certificate establishes APK identity. To verify data preservation, install v2.2.3 on a test device, seed the fixtures above, and upgrade in place to the signed candidate. Record the results before publishing a GitHub release.
