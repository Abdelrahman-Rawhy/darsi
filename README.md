# Darsi (درسي)

*Darsi* means "my lesson" in Arabic.

**Study like it's a game.** Darsi turns a course into a map you walk through: read a short lesson, beat its quiz, fight a timed boss exam, and earn XP, coins, streaks and badges along the way. Every question you get wrong goes into a Revenge deck until you beat it twice.

It's a free, open-source Android app. It works offline, and new lessons download by themselves, so you don't need to reinstall anything.

<p>
  <img src="docs/map.jpg" width="200" alt="Course map">
  <img src="docs/lesson.jpg" width="200" alt="Lesson">
  <img src="docs/quiz.jpg" width="200" alt="Quiz question">
</p>
<p>
  <img src="docs/boss.jpg" width="200" alt="Boss exam">
  <img src="docs/cards.jpg" width="200" alt="Flashcards">
  <img src="docs/quests.jpg" width="200" alt="Daily quests">
</p>

## Download

1. Open [**Releases**](https://github.com/Abdelrahman-Rawhy/darsi/releases/latest) and download `Darsi.apk`.
2. Open it on your Android phone. If Android asks, allow installs from your browser or files app.
3. That's it. Darsi updates itself from now on (see below). Your progress always stays.

Android 7.0 or newer.

## What's inside

| Part | What it does |
| --- | --- |
| **Focus** | The app opens here. Pick 25, 50, 60 or 90 minutes, write what you're working on, and follow the study steps (cards due, next lesson, 10 questions, Revenge deck). Leaving the app is counted; finish without leaving for bonus XP. You get a notification when the session ends. |
| **Daily minimum and streak** | Your streak only grows on days you hit your minimum: 10 questions or 15 focused minutes (change it in Settings). One streak freeze a week saves you if you miss a single day. |
| **Weekly report** | An honest look at the last 7 days: days you hit the minimum, minutes, questions, right answers, your weakest topics, and how it compares with the week before. No fake praise. |
| **Map** | Every topic is a stop on a winding path. Done stops turn gold, and the next one pulses. |
| **Lessons** | Short points plus one "exam trap" per topic: the mistake people make most. |
| **Quiz** | Pick a topic and a level (Easy, Medium, Hard, Extreme). Rounds of 10, with "select all" questions and code-output questions. |
| **Boss exam** | 20 questions, 5 per level, worth 1 / 2 / 3 / 5 points, with a 30-minute timer and a score per topic. **Practice** shows answers as you go; **Exam mode** works like a real exam: flag, jump between questions, submit, then review your mistakes. |
| **Revenge deck** | Every wrong answer lands here. Get it right twice in a row and it's gone for good. |
| **Flashcards** | Spaced repetition like Anki: tap to see the answer, then pick Again, Hard, Good or Easy. Each card comes back right when you're about to forget it. |
| **Courses** | Switch courses, add ready-made course packs from this repo, or import your own course file or Anki flashcards. |
| **Quests** | Daily quests that reset each morning, a session tracker, your own quests, and a 30-day habit grid. |
| **Sync** | Optional. Sign in with email in Settings and your XP, streak, cards, lessons and imported courses follow you to every device. Progress from both devices is merged, so nothing is lost. |
| **Daily reminder** | A notification at the time you pick, every day. |
| **Badges and stats** | 12 badges, plus a bar for each topic showing how often you get it right. |

The app uses sound effects only, with no music, and you can turn them off.

## The built-in guide

Darsi ships with a short **Darsi guide** course that shows how everything works (Focus, the map, quizzes and exam mode, flashcards, imports and sync). Your real courses come from your own files: import a course pack or an Anki deck from the Library.

Lessons can be rich: several parts, code examples with their output, key points and exam traps. Quizzes support single answers, **Select ALL** and **typed answers** (the app ignores spaces and quotes when it checks them).

## Course packs and Anki import

Open **Me → Courses** in the app:

- **Get more courses** lists any shared packs in [`packs/`](packs/) (empty for now). Tap **Add**, and the course appears with its own map, quiz, flashcards and tracker.
- **Import** opens the popular flashcard formats right on the phone, even offline:

  | Format | From |
  | --- | --- |
  | `.apkg`, `.colpkg` | Anki decks, old and new formats. Cloze cards become one card per gap. |
  | `.xlsx` | Excel or Google Sheets: front in column A, back in column B |
  | `.csv`, `.tsv`, `.txt` | Quizlet, Anki "Notes in Plain Text", Brainscape: one card per line, split by a Tab, semicolon or comma |
  | `.json` | Darsi course packs (map, lessons, questions, flashcards). The format is shown in the guide's "Your courses" lesson. Imported packs stay private on your device and in your account if you sync. |

  Pictures and sounds inside Anki decks come along too (they stay on the device; sync carries the cards, not the media).
- **Copy** on any course gives you its file, so you can share it with a friend.

To publish a new pack: add `packs/your-course.json` (same format as a course in `content.json`, plus a `version`), list it in `packs/index.json`, and run `python3 tools/check_content.py`.

## Add your own course

All lessons, questions and flashcards live in one file: [`content/content.json`](content/content.json). Edit it, push, and every phone with the app gets the new content the next time it opens.

A question looks like this:

```json
{
  "topic": "np",
  "level": 2,
  "q": "What does this give?",
  "code": "x = np.array([[1, 2], [3, 4]])\nx.sum(axis=0)",
  "options": ["[3, 7]", "[4, 6]", "10", "[[4, 6]]"],
  "answer": [1],
  "why": "axis=0 goes down the rows: one sum per column."
}
```

- `level`: 1 = Easy, 2 = Medium, 3 = Hard, 4 = Extreme.
- `answer`: the option numbers that are right, starting at 0. Put more than one number for a "select all" question.
- `code` is optional. Use `\n` for new lines.
- For a **typed answer**, leave `options` and `answer` empty and add `"accept": ["right answer", "another accepted form"]`.

A course also has `topics` (short id → name), a `map` (the stops in order), `lessons` (for each stop: an optional `intro`, `sections` with `h`, `p`, `list`, `code`, `out` and `note`, plus `points` and `traps`), `flashcards` (`[front, back]` pairs) and a `tracker`. Add a second object to `courses` and the app shows a course picker on the home screen.

Before you push, run the checker. It catches broken answers and missing topics:

```bash
python3 tools/check_content.py
# a private pack file can be checked too:
python3 tools/check_content.py my-pack.json
```

## How updates work

Darsi updates itself, so you only download the APK once.

- **App updates** (new features, fixes, design): the app checks this repo when it opens. If `update/version.json` has a higher `v`, it downloads `update/app.html` in the background and shows **Update ready → Restart now**. The next start uses the new version.
- **New APK versions** (rare, only for changes to the Android part): if `apk` in `version.json` is higher than the installed build, the app shows **New app version → Download**. It downloads the APK and opens Android's installer. The first time, Android asks you to allow installs from Darsi.
- **Lessons and questions**: `content/content.json` is downloaded each time the app opens.

You can also check by hand in **Badges → App version → Check for updates**.

## Sync and privacy

Sync uses Firebase (Authentication + Cloud Firestore), called directly over REST with no SDK. Each user's data lives under `users/{uid}`, and the security rules only let a signed-in user read and write their own folder:

```
match /users/{uid}/{document=**} {
  allow read, write: if request.auth != null && request.auth.uid == uid;
}
```

The Firebase web API key in `web/index.html` is a public project identifier, not a secret; the rules above are what protect the data. If you fork Darsi, create your own Firebase project and put your own key and project ID in the `FB` constant.

## How it's built

```
content/content.json      lessons, questions, flashcards (the part you edit most)
web/index.html            the whole app: one HTML file with its CSS and JavaScript
update/version.json       version numbers and "what's new" notes for self-updates
update/app.html           the built app that installed phones download (made by bundle.py)
tools/bundle.py           builds the app page with the content inside, plus the boot loader
tools/check_content.py    checks content.json and the course packs
app/src/main/assets/lib/  sql.js, JSZip and fzstd, used to read Anki and Excel files offline (MIT)
app/                      a small Android wrapper that shows the page in a WebView
.github/workflows/        builds the APK and checks the content
```

- **No framework.** After `python3 tools/bundle.py`, open `app/src/main/assets/app.html` in a browser.
- **Releasing an update:** change `web/` or `content/`, raise `v` in `update/version.json`, run `python3 tools/bundle.py`, and push. Raise `apk` too only when you change the Android code in `app/`.
- **Progress** (XP, streak, Revenge deck) is saved on the device with `localStorage`. Use **Badges → Backup** to copy it to another phone.
- **Content updates:** when the app opens, it downloads `content/content.json` from this repo. If the file's `updated` date changed, it switches to the new content and keeps a copy for offline use.
- **APK builds:** every push to `main` that changes the app runs GitHub Actions, builds a signed APK and publishes it as a new release. Changes that only touch the content don't build a new APK, because they don't need one.

### Build it yourself

```bash
python3 tools/bundle.py
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Or open the folder in Android Studio, run `python3 tools/bundle.py` once, and press Run.

## Contributing

Ideas, bug reports and new questions are all welcome.

1. Fork the repo and make a branch.
2. Add or fix content in `content/content.json`, or change the app in `web/index.html`.
3. Run `python3 tools/check_content.py`.
4. Open a pull request and say what you changed.

Please write questions in your own words. Don't copy questions from real exams or paid courses.

## A note on signing

The signing key (`app/darsi.keystore`) is in the repo on purpose, so GitHub Actions can sign every build the same way and updates install over the old app. That's fine for a free study app, but it means anyone could sign an APK that looks like Darsi. **Only install APKs from this repo's Releases page.**

## License

[MIT](LICENSE) © 2026 Abdelrahman Rawhy

## Privacy

See [PRIVACY.md](PRIVACY.md). No ads, no tracking.
