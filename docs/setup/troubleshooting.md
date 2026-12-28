# Troubleshooting for a developer

What goes wrong during development and what to do. The first run and Java are in the root `README.md` § Troubleshooting.

Related: `setup/commands.md`, `setup/config-and-secrets.md`.

## Build

| What you see | Why | What to do |
|---|---|---|
| Every Gradle task fails, even `clean` | A key is missing | Both values in `local.properties` or in the environment (`setup/config-and-secrets.md`) |
| Changed a key, the app works with the old one | The keys are baked in at build time | Rebuild: `generateApiConfig` updates them |
| `Cannot access class …` | A type from a public API is hidden behind `implementation` | `api` for that dependency (`setup/gradle-conventions.md` § api and implementation) |
| Gradle complains about a module that does not exist | The IDE remembers the old structure | Sync, then look into `settings.gradle.kts` and `.idea/gradle.xml` |
| The build "passed", but nothing has changed | The exit code belonged to `tail`, not to Gradle | Look for the `BUILD SUCCESSFUL` line |
| Many compile errors at once | Most follow from the first one | Fix the first, build again |
| No `jpackage` for the installer | The Java of Android Studio does not have it | Gradle downloads Azul itself, network is needed |

## Run

| What you see | Why | What to do |
|---|---|---|
| Koin does not find a class at launch | The module class has not all three annotations | `@Module`, `@Configuration`, `@ComponentScan` (`code/di.md` § Rules) |
| Sign-in ends with an error in the browser | The return address is not in the list of the application on unsplash.com | Add both addresses (`setup/config-and-secrets.md` § User sign-in) |
| Everything answers with "too many requests" | The limit of 50 requests an hour is spent | Wait for the next hour, or run the demo build; the rest of the limit is in the settings of the app |
| A list shows old data | It is younger than its lifetime | Pull to refresh: it always asks the backend |
| The release crashes, debug works | R8 or ProGuard removed a class | `missing_rules.txt`, a rule for that class only (`setup/gradle-conventions.md`) |

## Tests

| What you see | Why | What to do |
|---|---|---|
| A press in a test does nothing | The protection from a double press uses the real clock | `forgetLastPress()` or `press` from `core:testing` |
| The text of a snackbar is empty | It is read from resources in another thread | Wait with `awaitShown()` |
| `verifyRoborazziJvm` has nothing to compare with | The accepted pictures are only on your computer | Record them on the code before the change (`code/testing.md` § Pictures of the screens) |
| A test fails every other time | A bug in the test or in the code | Look for the cause, do not rerun |

Solved a problem that is not here: add a line. What you see goes first, that is what people search for.