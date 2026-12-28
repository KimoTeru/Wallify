# Release and dependencies

What to do before releasing a version, how to update libraries and what to check if the app becomes commercial.

Related: `setup/commands.md`, `code/performance.md`, `setup/config-and-secrets.md`.

## Order of a release

1. **Version.** `VERSION_CODE` and `VERSION_NAME` in `ProjectConfig`. The number: a big change is the first digit, a new
   capability the second, fixes the third. `VERSION_CODE` always grows: with the old one Android will not install the
   update.
2. **Checks.** The full run (`code/testing.md` § Run before handing over) is green, there are no failed or disabled
   tests.
3. **Speed.** The Baseline Profile is recorded again, the startup and all screens are measured and fit the budget
   (`code/performance.md` § Budget).
4. **Build.** `./gradlew buildRelease`, without `-PskipTests`. Check exactly this build, not the debug one: R8 and
   ProGuard can remove a needed class, and that shows only here. `buildRelease` does not open the app: a green result
   does not mean it starts.
5. **By hand on the release**, Android and Desktop: clean install, sign-in, feed, photo, download, wallpaper, sign-out.
   Then an install over the previous version: the sign-in and settings are kept.
6. **Database.** Before the first public release the database version is 1, on a schema change the cache is created
   again (`architecture/data.md` § Storage). After it a schema change requires a migration and a test for it.
7. **Tag** `v<version>` in git and a list of changes in the user's words: what they will see, not which classes changed.

Found an error at steps 2–5: fix it and start from step 2: only the build we release counts as checked.

## Dependencies

- **A new one** only if your own solution is noticeably more expensive: first the standard library and what is already
  connected (`gradle/libs.versions.toml`). Before connecting, look: is the project alive (last release, answers to
  issues), what license, how much it weighs, does it work on Android and JVM. Propose it to the user (`code/quality.md`
  § Order of work).
- **The license** must allow a closed commercial app: Apache 2.0, MIT, BSD fit. Do not connect GPL and AGPL: they
  require opening the code of the whole app. LGPL and "source available" only after the user's decision.
- **An update** is a separate change, one library or a related group at a time: otherwise it is unclear what broke it.
  Read the list of changes, run everything, for Compose and Haze also the measurements and the pictures of the screens.
- **Alpha and beta** only with the reason in a comment next to the version; the stable one is out: move to it.
- A library only for tests and measurements does not get into the app: `commonTest`, `jvmTest`, `:benchmark`.

## If the app becomes commercial

Decisions that cannot be put off until the release day:

- **Backend keys** leave the app for your own proxy server: they can be extracted from a ready build
  (`setup/config-and-secrets.md`, rule 6).
- **Unsplash terms.** A demo key gives 50 requests an hour; for a bigger one the app is checked against the
  [API rules](https://help.unsplash.com/en/articles/2511245-unsplash-api-guidelines): a link to the author, a download
  notice, picture addresses as they are.
- **Signing.** Your own key instead of the debug one, with a backup copy outside the repository: a lost key means the
  app cannot be updated. Desktop requires paid Apple and Windows certificates.
- **Crashes at users.** Report collection, consent to it and a privacy policy are needed. A report does not contain the
  token, email or addresses with keys.
- **Other people's licenses.** A screen with the list of libraries and their licenses: Apache 2.0 and MIT require it.
- **Your own license** (`LICENSE`, MITNC-1.1) allows everyone, except the AI developers listed in it, to use the code
  and sell it: "NC" in the name is "No Capture", not "non-commercial". Need protection from copies of the app: change
  the license before publishing: a permission already given for old code cannot be revoked.
- **Other people's contributions.** The rights to submitted code stay with the author: contribution terms are needed
  before the first pull request from someone else.