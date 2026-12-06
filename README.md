# Tic Tac Toe — Android (Java, fully offline)

## Kya hai isme
- Splash screen → animated logo + Start button
- Menu screen → Settings (volume + vibration + theme + **Check for Updates**), **Play Mode** (**Human vs Human** / **Human vs Bot** with Easy, Intermediate, Extreme levels), **Local Leaderboard** (read-only device-locked Bot High Score), Board Size (3x3 / 4x4 / 5x5), Rounds (1-10), Player names
- Game screen → dynamic NxN board, blue/red glow turn indicator, random color allotment (once per match) + random symbol (X/O) allotment, live score, **8 emotion emoji reactions** on both players' sides in Human vs Human mode, and live Bot score / High Score celebration banner in Human vs Bot mode
- Result screen → winner announcement with trophy animation, Bot score summary & animated **Congratulations New High Score** celebration, Play Again / Main Menu
- **In-App GitHub Auto-Updater (`UpdateManager`)** → Menu khulne par silent check aur Settings me manual "Check for Updates" button; nayi release milne par APK background me download karke Android package installer launch karta hai (bina website khole direct in-app update!)

Gameplay 100% offline rehta hai (koi ads ya user tracking nahi). Internet permission sirf GitHub Releases (`releases/latest`) se app update check/download karne ke liye use hoti hai. Sab kuch on-device `MODE_PRIVATE` SharedPreferences me store hota hai (settings + integrity-checked Bot High Score). Match scores sirf current session ke RAM me rehte hain aur Human vs Human matches leaderboard ko affect nahi karte.

## Future Release Banane ka Rule (Auto-Updater ke liye)
1. `app/build.gradle` me `versionCode` increment karo (`3 -> 4 -> ...`) aur `versionName` set karo (jaise `"1.1.2"`).
2. GitHub Release ka tag `v<versionName>` rakho (jaise `v1.1.2`) aur built APK asset ka naam **`TicTacToe.apk`** rakho.
3. Existing users ko app ke andar hi automatic update notification mil jayega aur AppShelf ka `releases/latest/download/TicTacToe.apk` link bhi hamesha latest APK serve karega.

## Security jo already handle hai
- `android:exported="false"` har activity pe (sirf launcher activity exported hai, jo required hai)
- `android:allowBackup="false"` aur `dataExtractionRules` se local prefs cloud backup me nahi jaate
- `usesCleartextTraffic="false"` + `network_security_config` — app kabhi bhi plaintext HTTP nahi bolega (waise bhi koi network call hi nahi hai)
- Release build me `minifyEnabled true` + `shrinkResources true` (R8/ProGuard) taaki code obfuscate ho aur APK chhota bane
- Player name input sanitize hota hai (control characters strip, length capped) taaki koi malformed input UI ya storage ko na todeE
- Koi hardcoded secret/API key nahi hai kyunki koi backend hi nahi hai

## Step 1 — Project open karo
1. [Android Studio](https://developer.android.com/studio) install karo (agar pehle se nahi hai) — latest stable version.
2. Android Studio kholo → **Open** → is `TicTacToe` folder ko select karo.
3. Pehli baar open karne pe Android Studio khud Gradle wrapper generate/sync kar lega (internet chahiye hoga sirf isi one-time setup ke liye, build dependencies download karne ke liye — app khud offline hi rahega).
4. Sync complete hone do (niche status bar me dikhega).

## Step 2 — Emulator ya real phone pe run karo (testing ke liye)
- **Emulator**: Android Studio me top toolbar se koi bhi virtual device select karo (ya naya banao: Tools → Device Manager) → green ▶ Run button dabao.
- **Real phone (USB)**:
  1. Phone me Settings → About Phone → "Build Number" ko 7 baar tap karo (Developer Options unlock hoga).
  2. Settings → Developer Options → **USB Debugging** ON karo.
  3. Phone ko USB se laptop se connect karo, "Allow USB Debugging" popup accept karo.
  4. Android Studio me apna device dropdown me dikhega → Run button dabao. App seedha phone pe install ho jayegi.

## Step 3 — Signed release APK/AAB banao (Play Store ke liye)
1. Android Studio me: **Build → Generate Signed Bundle / APK**.
2. **Android App Bundle (.aab)** select karo (Play Store ke liye recommended format) — ya APK agar directly share karna hai.
3. **Create new...** pe click karke apni keystore banao:
   - Keystore path save karo (isse safe rakho, dobara app update karne ke liye yehi keystore chahiye hoga — kho gaya toh Play Store pe app update nahi kar paoge).
   - Password, alias, aur validity (jaise 25+ saal) set karo.
4. **release** build variant select karo → Finish.
5. Build complete hone pe Android Studio ek notification dega "APK/Bundle generated" — us path pe tumhari signed `.aab`/`.apk` file milegi (usually `app/release/`).

## Step 4a — Directly phone pe install karwana (Play Store ke bina, "sideload")
1. Signed `.apk` file (Build → Generate Signed Bundle/APK me APK option choose karke) phone pe bhejo (WhatsApp, email, USB, Google Drive — koi bhi tarika).
2. Phone pe us file ko open karo. Agar pehli baar hai toh Android "Install from unknown sources" permission maangega — us app ko allow karo (jaise File Manager ya Chrome, jisse file open kar rahe ho).
3. Install ho jayegi, app drawer me "Tic Tac Toe" dikhega.

## Step 4b — Google Play Store pe publish karna (public launch)
1. [Google Play Console](https://play.google.com/console) pe account banao (**one-time $25 registration fee** Google leta hai).
2. **Create app** → app ka naam, category, default language fill karo.
3. Store listing complete karo: short/full description, screenshots (kam se kam 2), feature graphic (1024x500), app icon (512x512 PNG — humara vector icon export karke banwa sakte ho).
4. **Production** (ya pehle **Internal testing** track, jisse tum khud pehle test kar sako) me jaake apni `.aab` file upload karo.
5. Content rating questionnaire fill karo (ye ek simple family-friendly game hai, "Everyone" rating milega).
6. Data safety form fill karo — batana hai ki app koi user data collect nahi karti (kyunki genuinely nahi karti).
7. Submit for review — Google usually 1-3 din me review kar deta hai, uske baad app live ho jayegi Play Store pe.

## Future addition (optional backend)
Agar future me online multiplayer, cloud leaderboard, ya cross-device match history chahiye ho, toh Firebase (Firestore/Realtime DB + Auth) sabse kam-effort backend hoga — abhi ka code isse independent hai, toh integrate karna easy rahega bina existing game-logic todke.
