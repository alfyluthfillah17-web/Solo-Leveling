# Solo Leveling Android App — V9 Hunter Interface Rebuild

## Interface update

- Added a neon-blue Hunter launcher grid on the System dashboard for Status, Quest, Training, Inventory, Jogging, Analytics, Prayer Quest, Achievements, About, and Settings.
- Kept the full Hunter identity / rank / level / EXP hero card on the home dashboard; feature pages now open with a compact page identity and their own focused content panels.
- Retained the animated holographic angular panel renderer and persistent bottom command dock.
- Preserved the existing feature logic and data layer, including EXP, levels, rank, quests, PPL training, GPS jogging, analytics, inventory/nutrition, prayer, reminders, language preference, and local save data.

## Build APK with GitHub Actions

1. Push the project to the `main` branch (or run **Build Android APK** manually from Actions).
2. Open the repository's **Actions** tab.
3. Select the latest successful **Build Android APK** run.
4. Download the `Solo-Leveling-APK` artifact.

## Local build

Requirements: JDK 17, Android SDK Platform 35, and Gradle 8.9.

```bash
gradle --no-daemon clean assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

The active Android source set is `app/src/main/java`.

## UI V2 – Full Page Visual Rebuild
- Unified neon-blue holographic hero panels across Home, Status, Daily Quest, PPL Training, Jogging, Analytics, Inventory/Nutrition, Prayer Quest, Achievements, About, and Settings.
- Refined shared panel headings, gradients, borders, and action buttons.
- Preserved existing page logic, local persistence, GPS tracking, reminders, language selection, and quest progression.
- V2 is a visual layer update; build and test on Android before release.
