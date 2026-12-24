## Showcase
<!-- Session 16: press Copy for README on the lesson page and paste the block over these lines. -->
**<title>**: <one sentence>
Option: <option>. Signature feature: <sentence>. Extension: <name>.
Two mistakes my assistant made, and how I caught them:
1. <mistake 1>
2. <mistake 2>
Ship List: <n> of 8.

## Pictures

My own app, drawn by the session check.

<!-- pictures: the check fills this in -->
None yet.
<!-- end of pictures -->

## Start it from a clean copy

1. Install Android Studio from developer.android.com/studio with the standard setup.
2. On this repository's page press Use this template, then Create a new repository. Make it private.
3. In Android Studio choose Clone Repository, paste your repository's address and wait for the first sync to finish.
4. Pick your option in the Terminal tab: `./gradlew option -Ppick=a` (or `b`, or `c`).
5. Save and check: `./gradlew save s02 -Pmsg="my app"`. A line that starts with `C2C_CHECK` means it builds and starts.
6. With a phone or the emulator: press Run. With no device: open `snapshots/home.png`. The check draws it.

On Windows, if `./gradlew` isn't recognized, type `gradlew` with no dot and slash.

You don't need to install Java. The Terminal uses the one inside Android Studio.

## The commands

One command ends every session, with that session's number: `./gradlew save s04 -Pmsg="what I did"`. It saves your work, runs the check, redraws your pictures and saves those too.

| Command | What it does |
|---|---|
| `./gradlew save s04 -Pmsg="what I did"` | Saves, then the session 4 check. Any session from `s01` to `s16`, except 9 |
| `./gradlew s04` | Only the check |
| `./gradlew save -Pmsg="what I did"` | Only the save. It prints the Git commands it runs |
| `./gradlew tryout` | Runs `rules/src/main/kotlin/Tryout.kt` (or press the green arrow beside `main`) |
| `./gradlew option -Ppick=a` | Copies a theme pack into `theme/`. Your `theme/mine.json` stays |
| `./gradlew snap` | Draws Home, Detail and Add into `snapshots/` |
| `./gradlew demo` | Draws the pictures of the demo path into `snapshots/demo/` |
| `./gradlew save mark s08 -Pmsg="version 1" -Pv=1` | Saves, marks version 1 (or `-Pv=2`) and checks. No mark goes on an app that doesn't build |
| `./gradlew reset` | Clears the app's stored data on a connected phone or emulator |
| `./gradlew checkpoint -Ps=05` | Opens the session 5 checkpoint in place. Your own work is kept on a side branch, and it prints how to get it back |

## Run it on a phone or the emulator

A phone: open Settings, then About phone, and tap Build number seven times. That switches on Developer options. Open them (often under System) and switch on USB debugging. Plug the phone in and press Run.

The emulator ("C2C Phone"): in Device Manager make a phone with a small screen (Pixel 4 size) and the Android 14 (API 34) system image, x86_64 on Windows and Intel Macs or arm64 on Apple Silicon. It needs 16 GB of RAM to run well. You never need it: every step works with Tryout and the pictures.
