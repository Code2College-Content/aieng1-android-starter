# STACK

Everything this app may use. Versions are pinned in `gradle/libs.versions.toml`.

| Part | This course uses | Not allowed |
|---|---|---|
| Language | Kotlin | Java |
| Screens | Activities with XML layouts (Views) and view binding. Layout containers: LinearLayout, FrameLayout, ScrollView, RecyclerView. Widgets from AppCompat and Material Components | Jetpack Compose, Fragments, the Navigation component, ConstraintLayout, `findViewById`, Kotlin synthetics |
| Moving between screens | Intents with extras | Any navigation library |
| Data on the phone | Room, with KSP to build it. Calls run inside `lifecycleScope.launch` | Firebase, any network or sync library, SharedPreferences as the main store, `allowMainThreadQueries()` |
| Rules | Plain Kotlin functions in the `rules` module, with no Android in them | Rules written inside a click listener |
| The theme | JSON files in `theme/`, read with the small JSON reader in `rules/src/main/kotlin/Theme.kt` | A JSON library |
| Build | Gradle with the Kotlin build files the starter ships | Changing a version, adding a plugin |
| Used by the session check only | JUnit, Robolectric, AndroidX Test. The check uses these. You don't | Editing anything under `app/src/test` |
| Permissions | None | Any `uses-permission` line in the manifest |

If the assistant suggests something that isn't on this list, say no and ask again.
