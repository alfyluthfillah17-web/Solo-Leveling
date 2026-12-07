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

## Next Gen Hunter UI V2
- Dashboard now places the Hunter ID card at the center of the home experience, with profile image, Rank, Level, EXP progress, HP/MP, and a copy-ID action.
- Main navigation is condensed into a responsive three-column menu.
- Removed the decorative “Aura Bayangan Aktif” label. A subtle dark-blue smoke GIF now runs behind the interface; it pauses when reduced-motion / battery-saver mode is enabled.
- Tap interactions include a short holographic glitch nudge and haptic feedback (when enabled).
- Quest completion uses a blue Hunter System popup with the actual claimed EXP for Prayer, Daily, Jogging, Training Session, and Recovery rewards. Existing one-time reward claims remain the source of truth.
- NPC Mockery keeps the existing NPC GIF, reference laugh audio, and laugh-then-TTS sequence; its failure window now has a red horror frame, “QUEST FAILED” title, animated waveform, and TUTUP action. Dismissing it stops audio and speech.

## Build verification
The source archive and assets were checked for ZIP integrity, XML well-formedness, and Java delimiter balance. A Gradle/APK build and on-device animation/audio test were not run in this environment; use the GitHub Actions workflow to compile and test on the device.

## Final Hunter System UI refresh
- Home dashboard follows the supplied reference: centered Solo Leveling header, Hunter ID/profile card, EXP bar, seven status metrics, 2x4 feature grid, Daily Quest banner, and five-item bottom navigation.
- Replaced the missing `dark_aura.gif` dependency with a lightweight procedural dark-blue aura layer (radial smoke/energy glows) that animates behind the interface and respects reduced-motion / battery-saver settings.
- Quest-completed dialog now includes a blue holographic reward presentation, quest emblem/check indicator, and the same subtle dark aura behind the panel.
- NPC Mockery retains the supplied NPC GIF and laugh MP3. The laugh starts automatically when the failure dialog opens, followed by the configured Indonesian/English TTS taunt; closing the dialog stops both audio playback and speech.
- Existing quest rewards, profile data, PPL training, Prayer Quest, jogging GPS, reminders, settings, inventory, statistics, and persistence logic are retained.

Build note: Gradle is not installed in the execution environment, so APK compilation was not run here. The GitHub Actions workflow remains available for `gradle assembleDebug` verification.
