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
3. To update, install the new APK over the old one. Your progress stays.

Android 7.0 or newer.

## What's inside

| Part | What it does |
| --- | --- |
| **Map** | Every topic is a stop on a winding path. Done stops turn gold, and the next one pulses. |
| **Lessons** | Short points plus one "exam trap" per topic: the mistake people make most. |
| **Quiz** | Pick a topic and a level (Easy, Medium, Hard, Extreme). Rounds of 10, with "select all" questions and code-output questions. |
| **Boss exam** | 20 questions, 5 per level, worth 1 / 2 / 3 / 5 points, with a 30-minute timer and a score per topic. |
| **Revenge deck** | Every wrong answer lands here. Get it right twice in a row and it's gone for good. |
| **Flashcards** | Flip cards with a simple 3-box review: the ones you know show up less. |
| **Quests** | Daily quests that reset each morning, a session tracker, your own quests, and a 30-day habit grid. |
| **Badges and stats** | 12 badges, plus a bar for each topic showing how often you get it right. |

The app uses sound effects only, with no music, and you can turn them off.

## The starter course

Darsi ships with **AI & Machine Learning**: Python basics, NumPy, Pandas, plotting, preprocessing, linear and logistic regression, SVM, decision trees, random forests and ensembles. That's 74 questions and 40 flashcards. Every question was written for this app.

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

A course also has `topics` (short id → name), a `map` (the stops in order), `lessons` (`points` and a `trap` for each stop), `flashcards` (`[front, back]` pairs) and a `tracker`. Add a second object to `courses` and the app shows a course picker on the home screen.

Before you push, run the checker. It catches broken answers and missing topics:

```bash
python3 tools/check_content.py
```

## How it's built

```
content/content.json      lessons, questions, flashcards (the part you edit most)
web/index.html            the whole app: one HTML file with its CSS and JavaScript
tools/bundle.py           puts the content inside the page so the app works offline
tools/check_content.py    checks content.json
app/                      a small Android wrapper that shows the page in a WebView
.github/workflows/        builds the APK and checks the content
```

- **No framework, no build step for the web part.** You can open `web/index.html` in a browser after running `bundle.py`.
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
