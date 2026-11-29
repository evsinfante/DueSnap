# DueSnap – AI Deadline Finder for Students

**INFO-5126 Mobile Development Advanced · Final Project · Group 10**
Evelyn Infante Lumbreras · Jacob Liberatore · Adnan Nassan
**Due: Tuesday, December 1, 2026 at 11:59 PM**

Students have due dates scattered across course outlines. With DueSnap you **paste the text or snap a photo** of an outline. Google ML Kit finds every due date and turns each one into a **deadline card** (course, task, date, reminder). Cards are saved on the phone and **sorted by what is due next**, and a notification reminds you before each one.

---

## Contents
1. [How the project meets the requirements](#1-how-the-project-meets-the-requirements)
2. [How the app works](#2-how-the-app-works)
3. [Project structure](#3-project-structure)
4. [First-time setup (one person does this)](#4-first-time-setup-one-person-does-this)
5. [Push to GitHub](#5-push-to-github)
6. [Teammates: get the project](#6-teammates-get-the-project)
7. [Daily Git workflow](#7-daily-git-workflow)
8. [Who owns what](#8-who-owns-what)
9. [Testing and demo](#9-testing-and-demo)
10. [Troubleshooting](#10-troubleshooting)
11. [Recent changes (Nov 29)](#11-recent-changes-nov-29)

---

## 1. How the project meets the requirements

| Requirement | Where it is in the code |
|---|---|
| **AI / ML (Google ML Kit)** | `ml/DeadlineExtractor.kt` uses **Entity Extraction** (Natural Language API, finds dates in text) and **Text Recognition / OCR** (Vision API, reads text from a photo) |
| **MVVM** | **View** = fragments in `ui/` · **ViewModel** = `DeadlineListViewModel`, `ScanViewModel` · **Model** = `data/` (`Deadline`, `DeadlineRepository`) and `ml/` |
| **ViewBinding** | Every screen: `ActivityMainBinding`, `ActivityAboutBinding`, `FragmentDeadlineListBinding`, `FragmentAddBinding`, `FragmentReviewBinding`, `ItemDeadlineBinding`, `ItemCandidateBinding`, `DialogEditDeadlineBinding` |
| **Coroutines** | `viewModelScope.launch`, `suspend` functions, `withContext(Dispatchers.IO / Default)`, `StateFlow`, `Channel`, `Mutex`, `Task.await()` for ML Kit, `CoroutineWorker` for reminders, `repeatOnLifecycle` in fragments |
| **About activity** (what the app does + group members) | `AboutActivity.kt` + `activity_about.xml`. Opened from ⋮ → *About DueSnap* with the slide transition from class (`res/transition/slide_transition.xml` + 3 lines in `themes.xml`, `ActivityOptions.makeSceneTransitionAnimation`, `finishAfterTransition()`). Back arrow via `android:parentActivityName` in the manifest |
| **Portrait and landscape** | Long screens scroll (`ScrollView` in the Add screen, About screen and the add/edit dialog), so everything can be reached in both orientations. Rotating keeps the saved deadlines, the scanned text and the Review edits (ViewModels survive configuration changes) |
| DataBinding | Only required for Firebase projects. We use ML Kit, so it is not required. |
| Other class topics | Fragments + Navigation component, RecyclerView + ListAdapter/DiffUtil, ML Kit OCR (from the mock test), Activity Result APIs, WorkManager, notifications, activity slide transition (2D Animation, Week 4) |

**Why it's unique:** the class demos used ML Kit only to show raw text or faces from a sample image. DueSnap turns unstructured text into structured, saved deadlines.

---

## 2. How the app works

```
 Paste text ─┐
 Take photo ─┼─► OCR (Text Recognition) ─► Entity Extraction (dates)
 Pick image ─┘                                   │
                                                 ▼
                                 DeadlineParser: date + its line → course, task, date
                                                 │
                                                 ▼
                         Review screen (edit / untick) ─► Save
                                                 │
                         ┌───────────────────────┴───────────────────┐
                         ▼                                           ▼
            DeadlineRepository (JSON file)                ReminderScheduler (WorkManager)
                         │                                           │
                         ▼                                           ▼
            Home list sorted by due date                 Notification X days before, 9 AM
```

**Screens**
1. **My deadlines** (home): cards sorted by what's due next. Tick = done, tap = edit, swipe = delete (with Undo). The ⋮ menu has *Add manually*, *Send test reminder* and *About DueSnap*.
2. **Add deadlines:** paste text (or tap *Use sample text*), or *Take photo* / *Pick image*.
3. **Review deadlines:** every date found, with course, task, date and reminder days you can edit. Untick what you don't want, then **Save selected**.
4. **About DueSnap** (separate activity): what the app does and the Group 10 members. Slides in from the ⋮ menu; the back arrow slides it back out.

**How the parser guesses the task and course** (`ml/DeadlineParser.kt`)
- **Task:** the rest of the line the date is on, with words like "due", "on" and "Friday" removed. If that line has nothing left (common in tables), it uses the line above, unless that line has its own date (then the task is left as "Deadline" to fill in on the Review screen).
- Grade weights like "(10%)" or "25%" are removed from the task, and so is every date on the line (a line can hold two deadlines).
- **Course:** a course code such as `INFO-5126` on that line, or else the first course code anywhere in the text. Codes written with a long dash (`INFO–5126`, common when copying from Word/PDF) are found too and saved as `INFO-5126`.
- Dates that are only a month or year ("October", "Fall 2026") are skipped. Dates already in the past start unticked, and duplicates are removed.

**Storage:** deadlines are saved as JSON in the app's private storage (`filesDir/deadlines.json`). This keeps the setup simple (no Room/KSP plugin). If we want Room later, only `DeadlineRepository.kt` changes.

---

## 3. Project structure

```
DueSnap/
├── README.md                 ← this file
├── GRADLE_CHANGES.md         ← what to add to app/build.gradle.kts
├── .gitignore
└── app/src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/group10/duesnap/
    │   │   ├── DueSnapApp.kt               App class: shared repository + notification channel
    │   │   ├── MainActivity.kt             Main activity: toolbar + navigation host
    │   │   ├── AboutActivity.kt            About screen: what the app does + group members
    │   │   ├── data/                       ── MODEL ──
    │   │   │   ├── Deadline.kt             A saved deadline card
    │   │   │   ├── DeadlineCandidate.kt    A detected date waiting for review (editable)
    │   │   │   └── DeadlineRepository.kt   Load/save (coroutines + StateFlow)
    │   │   ├── ml/                         ── AI / ML ──
    │   │   │   ├── DeadlineExtractor.kt    ML Kit OCR + Entity Extraction
    │   │   │   └── DeadlineParser.kt       Dates + text → course/task candidates
    │   │   ├── reminders/
    │   │   │   ├── ReminderScheduler.kt    Schedules WorkManager jobs
    │   │   │   ├── ReminderWorker.kt       CoroutineWorker that fires the reminder
    │   │   │   └── NotificationHelper.kt   Channel + notification
    │   │   ├── ui/                         ── VIEW + VIEWMODEL ──
    │   │   │   ├── common/                 DeadlineDialog, DatePickers, FlowExt (collectWhenStarted)
    │   │   │   ├── list/                   DeadlineListFragment, DeadlineListViewModel, DeadlineAdapter
    │   │   │   └── scan/                   AddFragment, ReviewFragment, ScanViewModel, CandidateAdapter
    │   │   └── util/
    │   │       ├── DateUtils.kt            Day math, formatting, "In 3 days" labels
    │   │       └── SampleData.kt           Demo outline text with future dates
    │   └── res/
    │       ├── layout/        activity_main, activity_about, fragment_deadline_list, fragment_add,
    │       │                  fragment_review, item_deadline, item_candidate, dialog_edit_deadline
    │       ├── navigation/    nav_graph.xml
    │       ├── menu/          menu_list.xml
    │       ├── transition/    slide_transition.xml (About screen slide, same as the Week 4 demo)
    │       ├── drawable/      ic_add.xml, ic_notification.xml, ic_launcher_foreground.xml (app icon)
    │       ├── values/        strings.xml, colors_duesnap.xml, themes.xml
    │       └── xml/           file_paths.xml (camera photo location)
    └── test/java/com/group10/duesnap/
        └── DeadlineParserTest.kt   Unit tests for the parser (no emulator needed)
```

---

## 4. First-time setup (one person does this)

> Only **one** person creates the project and pushes it. Everyone else clones it (section 6). If all three create their own project, you'll have three projects to merge.

### 4.1 Create the empty project
1. Android Studio → **File → New → New Project → Empty Views Activity** → Next.
   (Use **Empty Views Activity**, NOT "Empty Activity". That one is Jetpack Compose.)
2. Fill in **exactly**:
   - **Name:** `DueSnap`
   - **Package name:** `com.group10.duesnap`
   - **Language:** Kotlin
   - **Minimum SDK:** API 24
   - **Build configuration language:** Kotlin DSL (build.gradle.kts)
3. Finish, and wait for the first Gradle sync to complete.

> Name and package matter. The code uses `com.group10.duesnap`, and the manifest uses the theme `Theme.DueSnap`, which Android Studio creates from the project name.

### 4.2 Copy the files in
In Android Studio switch the left panel from **Android** to **Project** view (dropdown at the top). Then copy each file from this package into the same path in your project. **Replace** the files that already exist:

| Replace these (already exist) | Add these (new) |
|---|---|
| `app/src/main/AndroidManifest.xml` | everything under `java/com/group10/duesnap/` except MainActivity |
| `app/src/main/java/com/group10/duesnap/MainActivity.kt` | `res/layout/` (all except activity_main), `res/navigation/`, `res/menu/` |
| `app/src/main/res/layout/activity_main.xml` | `res/drawable/ic_add.xml`, `res/drawable/ic_notification.xml` |
| `app/src/main/res/values/strings.xml` | `res/values/colors_duesnap.xml`, `res/xml/file_paths.xml` |
| `.gitignore` (project root) | `app/src/test/java/com/group10/duesnap/DeadlineParserTest.kt` |
| | `README.md`, `GRADLE_CHANGES.md` (project root) |

**Do not touch** `themes.xml`, `colors.xml`, the `mipmap` icons, or `xml/backup_rules.xml` / `xml/data_extraction_rules.xml`.
(Update Nov 29: `themes.xml` and the `mipmap-anydpi-v26` icons in the repo now include our changes, so cloning gets them. See section 11.)

Tip: copying in Finder/File Explorer is fastest. Unzip, then drag the `app/src` folder over your project's `app/src` and choose **Replace/Merge**.

### 4.3 Gradle
Follow **`GRADLE_CHANGES.md`**: add `viewBinding = true` and the dependencies, then **Sync Now**.

### 4.4 Run it
1. **Build → Rebuild Project** (generates the ViewBinding classes).
2. Run on an emulator or phone. Allow notifications when asked.
3. The **first scan needs internet** (ML Kit downloads the date model once, about 5 MB). After that it works offline.
4. Quick check: **Add deadlines → Use sample text → Find deadlines → Save selected**. You should see 5 cards on the home screen.

---

## 5. Push to GitHub

### Option A – from Android Studio (easiest)
1. **Settings → Version Control → GitHub → +** and log in to GitHub.
2. Top menu: **Git → GitHub → Share Project on GitHub** (older versions: **VCS → Share Project on GitHub**).
3. Repository name: `DueSnap`. Choose **Private** if the course requires it. Click **Share**.
4. In the "Add files for initial commit" window, check that **no** `build/`, `.idea/`, `.gradle/` or `local.properties` files are ticked. The `.gitignore` should already hide them. Then **Add**.

### Option B – from the terminal
First create an **empty** repo on github.com (no README, no .gitignore), then in the project folder run:
```bash
git init
git add .
git commit -m "Initial DueSnap project setup"
git branch -M main
git remote add origin https://github.com/<your-username>/DueSnap.git
git push -u origin main
```

### Invite teammates
On the repo page: **Settings → Collaborators → Add people**. Invite Jacob and Adnan by GitHub username. They must **accept the email invite** before they can push.

---

## 6. Teammates: get the project

1. Accept the GitHub invite (check your email).
2. Android Studio → **File → New → Project from Version Control** (or on the welcome screen, **Clone Repository**).
3. Paste the repo URL, e.g. `https://github.com/<owner>/DueSnap.git`, and click **Clone**.
4. Wait for Gradle sync. If Android Studio asks about the SDK location, accept the default (it creates your own `local.properties`).
5. **Build → Rebuild Project**, then run.

---

## 7. Daily Git workflow

Never work directly on `main`. One branch per task, small pull requests.

```bash
# 1. Start from the latest main
git checkout main
git pull

# 2. Make a branch for your task
git checkout -b feature/photo-input      # e.g. feature/reminders, fix/review-crash

# 3. Work, then commit often
git add .
git commit -m "Add gallery picker to Add screen"

# 4. Push your branch
git push -u origin feature/photo-input
```
5. On GitHub click **Compare & pull request**. A teammate reviews it and clicks **Merge**.
6. Everyone runs `git checkout main && git pull` to get the merged code.

In Android Studio the same steps are: **Git → Pull**, the branch name in the bottom-right corner → **New Branch**, **Git → Commit** (Ctrl/Cmd+K), **Git → Push** (Ctrl/Cmd+Shift+K).

**Avoiding conflicts**
- Pull `main` every day before you start, and merge at least once a day. The deadline is close.
- Tell the group chat before editing a shared file (`strings.xml`, `nav_graph.xml`, `build.gradle.kts`).
- If you get a conflict: Android Studio → **Git → Resolve Conflicts** → pick or merge each change → commit.

---

## 8. Who owns what

| Area | Owner | Files |
|---|---|---|
| **A – Capture & ML** | ___ | `ml/`, `ui/scan/AddFragment.kt`, `ScanViewModel.kt`, `util/SampleData.kt` |
| **B – Data & Reminders** | ___ | `data/`, `reminders/`, `DueSnapApp.kt`, `AndroidManifest.xml` |
| **C – UI & Navigation** | ___ | `ui/list/`, `ui/scan/ReviewFragment.kt`, `CandidateAdapter.kt`, `ui/common/`, `res/layout/`, `res/navigation/` |
| **Everyone** | All | Testing on real outlines, report, slides, demo |

**Timeline**
| Sprint | Dates | Milestone |
|---|---|---|
| 1 | Nov 18–20 | Project on GitHub, runs on every teammate's machine |
| 2 | Nov 21–25 | Text flow tested on real outlines; parser improvements |
| 3 | Nov 26–28 | Photo input + reminders tested on a real phone; **feature freeze Nov 28** |
| 4 | Nov 29–Dec 1 | Bug fixes, report, slides, backup demo video, **submit Dec 1** |

---

## 9. Testing and demo

**Unit tests:** open `app/src/test/.../DeadlineParserTest.kt` and click the green ▶ next to the class name. These test the task/course/duplicate logic without an emulator. There are 9 tests (5 original + 4 for the Nov 29 parser fixes); all pass.

**Manual test checklist**
- [ ] Sample text → 5 cards, sorted by date
- [ ] Paste a real course outline → dates found, tasks make sense
- [ ] Photo of a printed outline (real phone) → OCR text appears in the box, dates found
- [ ] Pick a screenshot of an outline from the gallery (works on the emulator)
- [ ] Edit a card, mark one done (moves to the bottom, struck through), swipe to delete, then Undo
- [ ] ⋮ → Send test reminder → notification appears in about 5 seconds
- [ ] Rotate the phone on each screen → nothing lost, no crash
- [ ] Turn the app off and on → cards are still there
- [ ] ⋮ → About DueSnap → slides in, shows the description + Group 10; back arrow slides back out
- [ ] Landscape: Home, Add, Review and About all look OK and can scroll to everything
- [ ] Landscape: open *Add manually* → you can scroll to the date button in the dialog
- [ ] Landscape: does the emulator's camera hole cover anything? (Only if yes: add `displayCutout()` to the insets)
- [ ] Photo of a real outline with a table → if tasks come out as "Deadline", type them on Review (OCR may read tables column by column)
- [ ] App icon on the home screen shows the whole calendar (not cut off)
- [ ] Keep the emulator in **light mode** for screenshots and the video (the "days left" colours are hard to read in dark mode)

**Emulator camera:** the emulator's camera shows a virtual room. Use **Pick image** with a screenshot of an outline instead. Drag an image file onto the emulator to add it to the gallery.

**Demo script (about 3 min)**
1. Empty home screen → **Add deadlines**.
2. *Use sample text* → **Find deadlines** → show the Review screen; edit one task name → **Save selected**.
3. **Pick image** (screenshot of a real outline) → the OCR text fills the box → more cards, list re-sorts.
4. Tick one as done, swipe one away + Undo.
5. ⋮ → **Send test reminder** → the notification appears.
6. ⋮ → **About DueSnap** → what the app does + group members (slide transition), back arrow.
7. Rotate to landscape and repeat the main screens (the project requires the video in portrait **and** landscape).
8. Explain: ML Kit OCR + Entity Extraction, MVVM, ViewBinding, coroutines.

---

## 10. Troubleshooting

| Problem | Fix |
|---|---|
| `Unresolved reference: databinding` / `FragmentAddBinding` | `viewBinding = true` is missing, or the project needs **Build → Rebuild Project** |
| `Unresolved reference: R` or wrong package | The project wasn't created with package `com.group10.duesnap`. Recreate it, or change every `package` line and the `android:name` paths in `nav_graph.xml` |
| `Theme.DueSnap not found` | The project name isn't DueSnap. In `AndroidManifest.xml` use the theme name in your `res/values/themes.xml` |
| "This Activity already has an action bar" crash | Your theme must be a `NoActionBar` theme (the default `Theme.Material3.DayNight.NoActionBar` is fine) |
| "Something went wrong" on first scan | No internet for the one-time ML Kit model download. Connect and try again |
| No dates found | The text needs real dates ("Oct 3", "November 28, 2026"). Relative dates like "Week 7" are not supported, so use *Add manually* |
| No notification | Allow notifications in system settings; the reminder fires at 9 AM X days before. Use *Send test reminder* to check |
| Camera button does nothing / crashes | Don't add the `CAMERA` permission to the manifest. On the emulator use *Pick image* |
| Push rejected | `git pull` first, fix any conflicts, then push again |
| Tasks show "Deadline" after scanning a table photo | OCR read the table column by column, so the task name isn't next to the date. Type the task names on the Review screen |
| "Days left" text hard to read | The phone is in dark mode. Switch the emulator/phone to light mode (dark-mode colours were not customised) |
| Dialog cut off in landscape | Scroll inside the dialog; the add/edit form is in a `ScrollView` |

---

## 11. Recent changes (Nov 29)

On branch `feature/rubric-fixes`:

| Change | Files | Why |
|---|---|---|
| **About screen** (new activity): what the app does + Group 10 members, opened from ⋮ with the Week 4 slide transition, back arrow via `parentActivityName` | `AboutActivity.kt`, `activity_about.xml`, `transition/slide_transition.xml`, `themes.xml`, `menu_list.xml`, `strings.xml`, `AndroidManifest.xml`, `DeadlineListFragment.kt` | Rubric: "An activity that lists what this app does, and the group members" (5%) |
| **Add/edit dialog scrolls** in landscape (wrapped in a `ScrollView`, same view IDs) | `dialog_edit_deadline.xml` | Rubric: portrait and landscape (5%) |
| **App icon fixed**: the calendar was cut off by the round mask; now centred | `drawable/ic_launcher_foreground.xml`, `mipmap-anydpi-v26/ic_launcher*.xml` | Look and feel |
| **Parser fixes**: removes grade weights like "(10%)", removes every date on the line, accepts long-dash course codes, doesn't use a line that has its own date as the task | `ml/DeadlineParser.kt`, `DeadlineParserTest.kt` (+4 tests) | Better tasks from real outlines (use of AI/ML) |

Decided **not** to change (to stay close to the class examples): no landscape-only layouts (screens scroll instead), no dark-mode colours (record in light mode), the add/edit dialog still closes if *Save* is tapped with an empty task (it shows a Toast and doesn't save, same idea as the `TextUtils.isEmpty` check in the Week 12 Firebase demo), and dialogs close if the phone is rotated while they're open (don't rotate with a dialog open in the video).
