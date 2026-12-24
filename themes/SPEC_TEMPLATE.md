# SPEC: {name}

Course: AI Engineering I: Android App Development
Option: {option_name}

## 1. Problem
People keep {many} in their head or in scattered notes and lose track of the ones that matter. This app keeps them in one place on a phone: look through them, add your own and mark the ones to come back to.

## 2. Users
One person, on their own phone. They come to look through the {many}, open one to read it, put the ones they want on their {saved_list} and add new ones. There are no accounts and nothing leaves the phone.

## 3. Inputs and outputs
Goes in: taps, and one form (the Add screen). Comes out: three screens. The data starts as the theme's records plus yours. From session 8 it lives in a Room database on the phone.

```
The entry rule (Add screen)
Goes in        name, blurb, category, number, as typed
               name: 1 to 40 characters after spaces at the ends are trimmed
               blurb: 0 to 140 characters (it may be empty)
               category: one of this option's four
               number: a whole number from 0 to 99
Comes back     Accepted, with the new {one}. It's stored and shows on Home
A bad entry    Refused, with one sentence that says what to fix
               Nothing is stored and what was typed stays on the form
```

## 4. Acceptance criteria, version 1 (provided, don't edit)

| # | Criterion | How to check it | Milestone | Status |
|---|---|---|---|---|
| AC1 | It builds and starts by following the README, with no errors | Run ./gradlew s02 and read the first sentence it prints. With a device: press Run and see Home | M1 | |
| AC2 | Home shows one row for every {one} in my data, each with its name, its category and its number | Count the rows (scroll, or open snapshots/home.png) and count the records | M2 | |
| AC3 | The count line above the list always matches the rows, and when I add or remove a record in my data the list follows with no code change | Add one record to mine.json, build again, read the count line (from session 8: run ./gradlew reset first) | M2 | |
| AC4 | The Add screen takes a good entry and it shows on Home. A bad entry is refused with a sentence that says what to fix, and nothing is added | Add one good {one}. Then try a blank name. Or run both in Tryout | M3 | |
| AC5 | Tapping a row opens Detail for that {one}. Save there marks it, and back on Home the row shows the mark and the {saved_list} count is right | Open two different rows, save one, go Back, read the count | M3 | |
| AC6 | Home reads its {many} from the Room database, not from the file | Run ./gradlew s08 and read the ac6 sentence. With a device: add a {one}, close the app from the recent apps list, open it | M4 | |
| AC7 | What I save or add is still there after the app is closed and opened again | The same, for a save | M4 | |
| AC8 | With the Saved switch on, Home shows exactly my saved {many}, and it's the database that picks them | Save two, switch Saved on, count the rows | M4 | |

## 5. Out of scope (provided)
- Accounts and sign in.
- Anything shared between phones or sent over the internet.
- Photos, the camera, location and notifications (each needs a permission).
- Publishing to an app store.
- A layout designed for tablets or for landscape (the app must not crash when rotated; it needn't look designed for it).
- Changing or deleting a {one} after it's added (that is extension A).
