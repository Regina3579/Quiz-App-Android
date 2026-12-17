# Quiz Island: Adventure & Fun — Android

The Android version of **Quiz Island**, a family trivia game: 10 islands,
1,000 questions, a sticker book, a trophy room, a free Daily Challenge and
five Pro challenge modes. After every round, *Learn From Mistakes* shows the
questions the player missed and lets them practise those again. A skippable
welcome tour and a "How to Play" card help new players, and Settings has
Rate and Share buttons behind a grown-up check.

It is a straight port of the iOS app, built from the *Android port guide*.
The questions, hint clues, stickers and awards are the iOS app's own data,
exported to JSON and loaded as is. Nothing is typed in again by hand.

| | |
|---|---|
| Package | `com.regina.quizisland` |
| Launcher name | **Quiz Island** (Settings shows the full name) |
| Phones | Android 8.0+ (API 26), target API 36, portrait only, light theme |
| Business model | Free. No ads, no accounts, no data collected, works offline. **Pro** is a Google Play subscription. |
| Language | English |

---

## 1. Build

Needs **JDK 17** and the **Android SDK (platform 36)**. Use any Android
Studio version that supports AGP 8.13, or the command line:

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:assembleRelease
```

| Output | Path | Size |
|---|---|---|
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` | ≈ 45 MB |
| Release APK (R8 + resource shrinking) | `app/build/outputs/apk/release/` | ≈ 32 MB |

For Google Play, build an App Bundle instead: `./gradlew :app:bundleRelease`.

### Release signing

Signing details are read from `keystore.properties` in the project root.
This file is **git-ignored and never committed**:

```properties
storeFile=../quizisland-upload.jks
storePassword=…
keyAlias=upload
keyPassword=…
```

Without this file, the release build is left unsigned.

### Tech stack (pinned versions)

| | Version |
|---|---|
| Android Gradle Plugin / Gradle | 8.13.2 / 8.14.3 |
| Kotlin (+ Compose and serialization plugins) | 2.2.21 |
| Jetpack Compose BOM | 2025.12.01 |
| Play Billing Library | 9.2.1 |
| Media3 ExoPlayer (music) | 1.11.1 |
| kotlinx-serialization-json | 1.9.0 |

Lint lists newer versions of these libraries. They are pinned on purpose to
a set that has been built and tested together. Upgrade them as one step and
run the tests again afterwards.

---

## 2. Project layout

```
app/src/main/
  assets/data/        questions, pro_questions, hints, stickers, achievements, game_rules (.json)
  res/drawable-nodpi/ 243 painted images (WebP)
  res/raw/            music + sound effects; keep.xml protects name-looked-up resources
  java/com/regina/quizisland/
    data/      Content (JSON → models), GameProgress (saved state), GemRules, DailyChallenge, ProMode
    game/      QuizSession, ProSession, ProQuestions — the rules, no UI
    billing/   ProStore — Play Billing, the only way Pro turns on
    audio/     Music (ExoPlayer, crossfade), Sound (SoundPool), Haptics
    ui/        Navigation (back stack with saved state per screen), QuizIslandRoot
    ui/components/  painted-art layout (FracRect/PictureBox), outlined text, sheets, effects
    ui/screens/     Map, Trail, Quiz, Pro hub/briefings/round/result, Pro unlock + Plans,
                    Sticker Book, Trophy Room, Name + Settings
tools/import_ios_assets.py   copies and converts the art, sounds and data from the iOS repo
store/play_store_icon_512.png
store/feature_graphic_1024x500.png   Play feature graphic (made from the game's own art)
store/listing.md                     store name, short and full description, ready to paste
```

**How the screens are drawn.** Each screen is one painted picture.
Buttons, numbers and text are placed on top of it at fixed fractions of
the picture (`FracRect`), so the layout matches the art at every screen
width. Global font scaling is fixed at 1 because the text has to fit
painted boxes. Each text item shrinks to fit its box instead.

### Re-importing the art and data

```bash
python3 -m pip install pillow
```

```bash
python3 tools/import_ios_assets.py /path/to/ios/Quiz
```

The script reads `docs/android/data/assets.json` in the iOS repo. It then:

- converts the images to WebP and skips the 29 images the app never uses;
- copies the sounds and the six JSON files;
- creates the launcher art and the 512 px Play icon.

---

## 3. Tests

```bash
./gradlew :app:testDebugUnitTest
```

42 JVM unit tests check the game logic against the real JSON data:

| Test | What it checks |
|---|---|
| `GemRulesTest` | Gem payouts, stars, streak bonuses and hint prices match `game_rules.json`, including each mode's best possible gems (50 / 95 / 95 / 105 / 110 / 130) |
| `ContentTest` | 10 islands × 10 levels × 10 questions, the Pro question tiers, stickers and free samples, unique awards with real prizes, and that every clue belongs to a real question |
| `QuizSessionTest` | Every question has a written clue; the hint and 50-50 rules; scoring a whole level; resuming a half-played level |
| `MistakesTest` | *Learn From Mistakes* lists exactly the wrong answers with what was picked; timeouts in timed modes; Perfect Run's last answer; picks survive a resumed level, and older saves without picks still work |
| `OnboardingTest` | The welcome tour and the "How to Play" card show once and stay closed after a restart; replaying the tour brings both back; the grown-up check accepts only the right product and stays in the times table; the share message ends with the Play link |
| `StoreLinksTest` | Rate opens this app's page in the Play Store app; Share opens the share sheet with the message and the Play link (Robolectric) |
| `DailyChallengeTest` | The weekday island schedule, 5 different questions, the same set all day, a new set the next day, and days counted at local midnight |

### Screenshots of every screen

```bash
./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*ScreenshotTest*'
```

This uses Robolectric with native graphics to draw all 41 screens and states at
393 × 852 dp into `app/build/screenshots/`, including every step of the
welcome tour, Settings, the grown-up check and the "How to Play" card.
These pictures are for checking the layout.

### Play Store screenshots

```bash
./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'
python3 tools/store_screenshots.py
```

`StoreScreenshotTest` captures eight real screens at 1179 × 2556 into
`app/build/store-captures/`, and the script adds a short caption above each
one, writing 1080 × 1920 PNGs to `store/screenshots/`. Captions and their
order are listed in `store/listing.md`.

---

## 4. Google Play setup

1. **Subscription.** In *Monetize → Subscriptions*, create the product
   **`quiz_island_pro`** with two auto-renewing base plans:
   **`monthly`** (P1M, ₹99) and **`yearly`** (P1Y, ₹599).
   - The app reads live prices from Play (`ProductDetails`).
   - Until Play answers, the buy button stays disabled and reads
     "Subscriptions not set up yet". Pro can never be bought at the
     placeholder price.
2. **Entitlement.** Pro is on only while Play reports an active, purchased
   subscription.
   - Purchases are acknowledged.
   - On every launch, and when the player taps *Restore Purchases*, the app
     checks again with `queryPurchasesAsync`.
   - When a subscription lapses, Pro locks again.
3. **Target audience and content.** The app is for children and adults. If
   you include ages under 13, the app must meet Google's **Families**
   requirements. The app has no ads SDK, which helps. Read the current
   policy before you pick the age groups.
4. **Data safety.** No data is collected and no data is shared. Purchases
   are handled by Google Play.
5. **Content rating.** Fill in the IARC questionnaire: no violence, no user
   content, no gambling. Expect *Everyone* / *PEGI 3*.
6. **Links.**
   - Privacy: `https://regina3579.github.io/quizisland-support/privacy.html`.
     Update this page to say that Google Play handles purchases.
   - Terms: the in-app link opens the Google Play Terms of Service.
7. **Store screenshots.** Use real captures of the game only.
   The iOS submission was rejected once for using promotional artwork.
   The Play set in `store/screenshots/` is real captures with a short,
   factual caption above each one (see §3, *Play Store screenshots*).

**Permissions in the final manifest:** `BILLING` and
`ACCESS_NETWORK_STATE`, both added by Play Billing. `INTERNET` is removed
on purpose: only the Play Store app talks to the network.

---

## 5. Differences from iOS and known limits

| Area | Android behaviour |
|---|---|
| Music | One track today (`music_map`). Every other track name falls back to it, until `music_pro` and others are added to `res/raw`. Music does not take audio focus, so it mixes with other apps like the iOS "ambient" session. It drops to 25 % while TalkBack is on. |
| Terms of Use link | iOS links to Apple's standard EULA. Android links to the Google Play Terms of Service. |
| Gems Rush briefing | The painting has a fixed "1" in its gem purse. iOS leaves it as it is. Android covers it and shows the player's real gem count. |
| Painted backgrounds | `pro_result_bg`, `pro_plans_bg` and `pro_info_bg` contain faint leftover panel edges and glow lines from the mock-ups. iOS shows them the same way. A cleaned export from the artist would remove them. |
| Tall phones | The Pro hub and the 941 × 1671 briefings are shorter than a 20:9 phone. They sit at the top of the screen, with the letterbox colour below, exactly like iOS. |
| ₹ sign | Shown with the system font where the rounded game font has no ₹ glyph. |
| Welcome tour, How to Play card | Android only for now. The tour shows once on the map after the name is entered (and once for players updating from 1.1.x). Skip ends it; Settings → Replay the Tour plays it again. |
| Rate, Share | Android only for now. In Settings, behind a grown-up check (a times-table sum with a typed answer). Rate opens the Play Store page. Google asks apps not to start the in-app review card from a button, so it is not used. Share opens Android's share sheet with a short message and the Play link. Neither needs the internet permission, and the game sends no data itself. |
| Learn From Mistakes | Android only for now. Result screens show "Learn My N Mistakes" when a round had wrong answers: a list of each missed question (your answer, the right answer, the fact), then a practice round of just those questions. Practice earns no gems and changes no progress. |

---

## 6. Release checklist

- [ ] `keystore.properties` and the upload key are in place (both git-ignored)
- [ ] `versionCode` / `versionName` raised in `app/build.gradle.kts`
- [ ] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:bundleRelease`
- [ ] Subscription and both base plans are active in Play Console
- [ ] Buy, cancel and restore tested on the internal testing track with a licence-tester account
- [ ] Data safety, content rating and target audience forms completed
