# Solo Leveling Android App — V8 Interface Rebuild

## UI changes in this build

- Rebuilt the main screen shell with a persistent bottom command dock.
- Replaced the previous horizontal menu rail with five primary destinations: System, Quest, Training, Jogging, and More.
- Moved secondary destinations (Hunter Status, Inventory, Prayer, Analytics, Achievements, About, Settings) into the More menu.
- Redesigned the player status panel with Hunter ID, rank badge, level progress, and EXP summary.
- Added a compact WIT clock strip and consistent System panel hierarchy.
- Kept the existing feature-page methods and underlying quest, training, jogging, profile, reminder, and settings logic intact.

## Build APK with GitHub Actions

1. Push the project to the `main` branch (or open Actions and run **Build Android APK** manually).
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
