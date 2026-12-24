# SPEC: My App

Course: AI Engineering I: Android App Development
Option: No option yet

## 1. Problem
People keep items in their head or in scattered notes and lose track of the ones that matter. This app keeps them in one place on a phone: look through them, add your own and mark the ones to come back to.

## 2. Users
One person, on their own phone. They come to look through the items, open one to read it, put the ones they want on their saved list and add new ones. There are no accounts and nothing leaves the phone.

## 3. Inputs and outputs
Goes in: taps, and one form (the Add screen). Comes out: three screens. The data starts as the theme's records plus yours. From session 8 it lives in a Room database on the phone.

```
The entry rule (Add screen)
Goes in        name, blurb, category, number, as typed
               name: 1 to 40 characters after spaces at the ends are trimmed
               blurb: 0 to 140 characters (it may be empty)
               category: one of this option's four
               number: a whole number from 0 to 99
Comes back     Accepted, with the new item. It's stored and shows on Home
A bad entry    Refused, with one sentence that says what to fix
               Nothing is stored and what was typed stays on the form
```

## 4. Acceptance criteria, version 1 (provided, don't edit)

| # | Criterion | How to check it | Milestone | Status |
|---|---|---|---|---|
| AC1 | It builds and starts by following the README, with no errors | Run ./gradlew s02 and read the first sentence it prints. With a device: press Run and see Home | M1 | |
| AC2 | Home shows one row for every item in my data, each with its name, its category and its number | Count the rows (scroll, or open snapshots/home.png) and count the records | M2 | |
| AC3 | The count line above the list always matches the rows, and when I add or remove a record in my data the list follows with no code change | Add one record to mine.json, build again, read the count line (from session 8: run ./gradlew reset first) | M2 | |
| AC4 | The Add screen takes a good entry and it shows on Home. A bad entry is refused with a sentence that says what to fix, and nothing is added | Add one good item. Then try a blank name. Or run both in Tryout | M3 | |
| AC5 | Tapping a row opens Detail for that item. Save there marks it, and back on Home the row shows the mark and the saved list count is right | Open two different rows, save one, go Back, read the count | M3 | |
| AC6 | Home reads its items from the Room database, not from the file | Run ./gradlew s08 and read the ac6 sentence. With a device: add a item, close the app from the recent apps list, open it | M4 | |
| AC7 | What I save or add is still there after the app is closed and opened again | The same, for a save | M4 | |
| AC8 | With the Saved switch on, Home shows exactly my saved items, and it's the database that picks them | Save two, switch Saved on, count the rows | M4 | |

## 5. Out of scope (provided)
- Accounts and sign in.
- Anything shared between phones or sent over the internet.
- Photos, the camera, location and notifications (each needs a permission).
- Publishing to an app store.
- A layout designed for tablets or for landscape (the app must not crash when rotated; it needn't look designed for it).
- Changing or deleting a item after it's added (that is extension A).

## 6. My signature feature (session 7)
Frame:
In one sentence:

| # | Criterion | How I'll check it | Status |
|---|---|---|---|
| SF1 | | | |
| SF2 | | | |
| SF3 | | | |

Out of scope for this feature:

Plan
1. SF1:
2. SF2:
3. SF3:

## 7. My extension (session 12)
Name:
E1:
E2:
Why this one:
If I run short I'll ship:
E1 status:
E2 status:

## 8. Notes at the freeze (session 15)
The place I trust least:
Finding:
I tried:
I saw:
