# Solo Leveling — Shadow Blue UI Rebuild

## UI / performance
- Unified blue-black Shadow Blue palette with cyan highlights.
- Switched text views to Android's built-in `sans-serif-condensed` font family to keep the APK light (no external font assets).
- Removed the constantly redrawn software-rendered hologram frame; panels are now transparent / borderless with restrained dark gradients.
- Kept the existing Hunter pages and game logic: profile, status, daily quests, PPL training, GPS jogging, analytics, inventory, prayer quests, achievements, reminders, and local progression.

## Language
- Indonesian and English remain selectable in Settings.
- The selected language is persisted in SharedPreferences and restored when the app opens.

## Data backup using a personal Gmail / Google Drive account
- Settings > Hunter Data Management > Back Up Data opens Android's document picker.
- Choose Google Drive and the user's personal Gmail account to save `SoloLeveling-Hunter-Backup.json`.
- After reinstalling the app, use Restore Data and select that backup file from Drive.
- This is a manual export/import flow, not automatic background sync. Automatic Drive sync requires a configured Google OAuth client and Drive API project.

## Back navigation
- The in-app back arrow and Android device Back button return to the previous visited page.
- If there is no previous page in the navigation stack, Back returns to Home.

## Build APK with GitHub Actions
1. Push the project to the `main` branch or run **Build Android APK** manually.
2. Open the repository's **Actions** tab.
3. Download the `Solo-Leveling-APK` artifact from the successful run.

The workflow uses JDK 17 and builds with `gradle assembleDebug`.
APK output: `app/build/outputs/apk/debug/app-debug.apk`.
