---
trigger: model_decision
description: Directory tree of the repository and where each kind of code lives. Read when adding, moving, or looking for files.
---

# Project Layout

Target layout. Items marked *(Pxx)* do not exist until that milestone lands. Update this file whenever files are added, moved, or removed.

```
PRD.md  AGENTS.md  README.md  LICENSE  PRIVACY.md
settings.gradle.kts  build.gradle.kts  gradle.properties  gradle/libs.versions.toml  gradlew  gradlew.bat
docs/
  PLAN.md  PROGRESS.md  DECISIONS.md  icon.png (README icon)
.agents/
  rules/   guide-engine.md  ai-scan.md  android-app.md  design.md  testing.md  project-layout.md  release-checklist.md  audit-rubric.md
  skills/  phone-check/SKILL.md  add-core-case/SKILL.md
core/
  build.gradle.kts
  src/main/kotlin/io/github/dhkysf/keenframe/core/
    Core.kt
    camera/  Fov.kt
    manual/  ManualStops.kt  EquivalentExposure.kt
    guide/   GuideConstants.kt  Level.kt  Placement.kt  Exposure.kt  Combine.kt  LumaHistogram.kt  BoxMapping.kt  SubjectSmoother.kt  TargetFrame.kt  GyroTracker.kt
    scan/    ScanConstants.kt  ScanPrompt.kt  ScanRequest.kt  ScanValidator.kt  ScanErrors.kt  ModelPresets.kt  ScenePresets.kt
    util/    Formatters.kt
  src/test/kotlin/io/github/dhkysf/keenframe/core/
    Fixtures.kt  FixturesTest.kt
    camera/  FovTest.kt
    manual/  ManualStopsTest.kt  EquivalentExposureTest.kt
    guide/   LevelTest.kt  PlacementTest.kt  ExposureTest.kt  CombineTest.kt  LumaHistogramTest.kt  CombineToggleTest.kt  BoxMappingTest.kt  SubjectSmootherTest.kt  TargetFrameTest.kt  FrameFromSubjectTest.kt  GyroTrackerTest.kt
    scan/    ScanRequestTest.kt  ScanValidatorTest.kt  ScanErrorsTest.kt  ScanHelpersTest.kt  ProviderRequestTest.kt  ProviderValidatorTest.kt  ProviderErrorsTest.kt  ScenePresetsTest.kt
    util/    FormattersTest.kt
  src/test/resources/
    guide/  level_cases.json  lowpass_cases.json  placement_cases.json  exposure_cases.json  combine_cases.json
    scan/   target_cases.json  request_golden.json  expected.json  error_cases.json  equivalent_exposure_cases.json
            responses/S01.json ... S13.json
            providers/request_golden.json  expected.json  error_cases.json  responses/PO01..PO07.json  PA01..PA04.json
    README.md
app/
  build.gradle.kts
  src/main/AndroidManifest.xml
  src/main/java/io/github/dhkysf/keenframe/
    MainActivity.kt  KeenframeApp.kt (if needed)
    camera/  CameraPreviewScreen.kt  CameraViewModel.kt  CameraBinder.kt  ManualControls.kt
    guide/  GravitySensor.kt  GyroSensor.kt  GuideAnalyzer.kt  GuideOverlay.kt  HintAnnouncementLimiter.kt  HintThrottle.kt
    scan/    ScanHttpClient.kt  ScanImage.kt  ScanTipCard.kt  ScanViewModel.kt
    settings/  ApiKeyStore.kt  SettingsRepository.kt  SettingsScreen.kt
    ui/      glass/Glass.kt  onboarding/OnboardingScreen.kt  theme/Color.kt  theme/Theme.kt  theme/Type.kt
    diagnostics/  CameraReportBuilder.kt  CameraReportScreen.kt
  src/main/res/  drawable/ic_settings.xml  drawable/ic_check.xml  drawable/ic_flash_on.xml  drawable/ic_flash_off.xml  drawable/ic_flash_auto.xml  drawable/ic_sparkle.xml  drawable/ic_launcher_background.xml  drawable/ic_launcher_foreground.xml  drawable/ic_launcher_monochrome.xml  values/strings.xml  values-in/strings.xml  xml/backup_rules.xml  xml/data_extraction_rules.xml  mipmap-anydpi/
  src/test/java/io/github/dhkysf/keenframe/  StringsParityTest.kt  HintAnnouncementLimiterTest.kt  HintThrottleTest.kt
```

Git-ignored: `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, `.gradle/`, `build/`, `.idea/` (except shared code style if any), `.codegraph/`, `AUDIT.md`, `RELEASE_NOTES_*.md`, `captures/`.
