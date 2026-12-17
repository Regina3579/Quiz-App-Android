# Google Play store listing — Quiz Island: Adventure & Fun

Paste these into **Grow users → Store presence → Main store listing**.
Every number below comes from the game's own data files.

## App name (max 30)

```
Quiz Island: Adventure & Fun
```

## Short description (max 80)

```
Explore 10 magical islands and answer 1,000 fun trivia questions for all ages!
```

## Full description (max 4000)

```
Quiz Island is a fun trivia quiz game for kids and families. Sail across 10 magical islands, answer 1,000 general knowledge questions, and learn a new fact with every answer!

🏝️ EXPLORE 10 MAGICAL ISLANDS
Travel from the Jungle Kingdom and Galaxy Quest to Dino Valley, Ocean Paradise, Explorer's Trail, Blossom Garden, Science Lab, Brain Castle, Ancient Kingdom and Champion's Summit. Each island has 10 levels of 10 questions about animals, space, dinosaurs, the ocean, nature, science, history and more.

📚 LEARN AS YOU PLAY
• Every question has a "Did you know?" fact, so each answer teaches something new.
• Learn From Mistakes: after each round, see the questions you missed with the right answers, then try them again.
• Stuck? Use a hint for a helpful clue, or 50-50 Magic to remove two wrong answers.
• Great for curious kids, homework breaks, family quiz nights and brain training for all ages.

⭐ EARN STARS, GEMS AND TROPHIES
• Win up to 3 stars on every level.
• Collect gems for every right answer, with bonuses for answer streaks and perfect rounds.
• Win 64 awards in the Trophy Room: island trophies, grand cups and special badges.

📅 DAILY CHALLENGE
Come back every day for 5 new questions and bonus gems.

📖 STICKER BOOK
Spend your gems on cute and epic stickers from 10 collections, 167 stickers in all. Place them anywhere on the pages, resize them, and write your own notes.

🗺️ EASY TO START
A short welcome tour shows how to play, use hints and find every feature. You can skip it, or replay it from Settings.

👨‍👩‍👧 MADE FOR FAMILIES
• No ads
• No account or sign-in
• No personal data collected
• Plays fully offline, so it is great for travel
• Rating and sharing sit behind a grown-up check

👑 QUIZ ISLAND PRO (OPTIONAL SUBSCRIPTION)
All 10 islands and all 1,000 questions are free to play. Quiz Island Pro adds:
• 5 Pro challenge modes: Timed Challenge, Lightning Round, Perfect Run, Gems Rush and Category Master
• The full sticker shop, with every collection
• Sticker book pages 6 to 25

Pro is available as a monthly or yearly subscription through Google Play. It renews automatically unless cancelled at least 24 hours before the end of the current period. You can manage or cancel it at any time in your Google Play account under Payments & subscriptions → Subscriptions.

Privacy policy: https://regina3579.github.io/quizisland-support/privacy.html
```

## Phone screenshots (2–8, upload in this order)

Files: `store/screenshots/01_map.png` … `08_trail.png`. Each is 1080 × 1920 (9:16), 24-bit PNG, no transparency.
Each one is a real capture of the game with a short caption above it. To rebuild them:

```
./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'
python3 tools/store_screenshots.py
```

| # | Caption | Screen |
|---|---------|--------|
| 1 | Explore 10 Magical Islands | Adventure Map |
| 2 | 1,000 Fun Trivia Questions | A question with Get Hint and 50-50 Magic |
| 3 | Learn Something New | Answered, with the "Did you know?" fact |
| 4 | Win Stars & Gems | Level result |
| 5 | Learn From Mistakes | Missed questions with the right answers |
| 6 | Fill Your Sticker Book | A decorated sticker page |
| 7 | Win 64 Trophies & Badges | Trophy Room |
| 8 | 10 Levels on Every Island | Island trail |

## Release notes for 1.2.0 (max 500)

```
<en-US>
• New welcome tour: learn how to play, use hints and find every feature. Skip it any time, or replay it from Settings.
• New "How to Play" tips on your first question.
• Rate and share Quiz Island from Settings (behind a grown-up check).
• Small fixes and improvements.
</en-US>
```
