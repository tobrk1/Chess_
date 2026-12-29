# Friends Chess

Offline two-player chess with a chess clock. Kotlin + Jetpack Compose, Android 7.0+.

## Get the APK without a computer
1. Put these files in a GitHub repository (keep the folder structure, including `.github`).
2. Open the repository's **Actions** tab and wait for **Build APK** to finish.
3. Download **FriendsChess-apk**, unzip it and open the APK on your phone.

## Or with Android Studio
Open this folder, wait for the sync, then choose Build > Build APK(s).

## Layout
- `engine/` rules, clock and match logic (pure Kotlin, unit tested)
- `ui/` screens and board drawing
- `GameViewModel.kt` connects the two

## Behaviour
- Leaving the app or returning to the menu pauses the game.
- Undo takes back one move and does not refund time.
- Threefold repetition and the fifty-move rule end the game automatically.
