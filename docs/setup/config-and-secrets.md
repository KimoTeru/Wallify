# Configuration and secrets

Where the backend address and access keys live and how they get into the app. Keys never get into git.

Related: `architecture/data.md` § Network, `setup/gradle-conventions.md`.

## Rules

1. The backend address is public and built into the code: the constant `API_BASE_URL` in `apiNetworkConfig`. It is not
   configured through the build or `local.properties`.
2. Do not write backend keys in code, `gradle.properties`, README or tests. The sources are `local.properties` (in
   `.gitignore`) and environment variables.
3. Tests use a made-up host (`https://api.example.com/`) and fake keys.
4. Both keys, the access key and the secret key, are mandatory, there are no default values. The check runs when the
   project is configured (the `wallify.api.config` plugin), not in a task: without either key Gradle Sync already fails,
   and a person who opens the project for the first time sees at once what is missing. The price: without the keys no
   Gradle task works, including tests and `clean`; in CI the keys are set as environment variables. Do not substitute an
   empty string for a key. The error is a `GradleException` with the full text: which values are missing, an example of
   the lines for `local.properties` and a link to this doc.
5. The access key goes into the static authorization header (`apiNetworkConfig`). The secret key does not get into
   requests: it is needed only where user authorization is exchanged for a token, and it arrives there as
   `ApiCredentials` from `core:network`. Do not log it or the access key: `ApiCredentials.toString()` hides the values.
6. The keys are baked into the build, so they can be extracted from a finished app. The backend requires keeping them
   confidential: for a public release move requests with keys to our own proxy, and leave only the proxy address in the
   app.
7. The user token is a secret too: it does not get into logs, error reports, examples or tests. Backups are turned off
   (`allowBackup="false"`, `data_extraction_rules`): do not add a new file with user data to them.
8. Add a new secret value the same way as the existing ones: `localSecret(name, default)` in `build-logic` →
   `GenerateApiConfigTask` → constant in `ApiBuildConfig` → binding in `NetworkModule`. The apps do not pass the values.
   If the value is mandatory, its name is added to `checkRequiredKeys` in `ApiConfigConventionPlugin`.

## Where the values come from

The name is the same in `local.properties` and in the environment:

```
API_ACCESS_KEY=…
API_SECRET_KEY=…
```

| What | Name |
|---|---|
| Access key (mandatory) | `API_ACCESS_KEY` |
| Secret key (mandatory) | `API_SECRET_KEY` |

- The sample file is `local.properties.example` in the root: add a new value there too, without the key itself.
- Name a new value the same way: `UPPER_SNAKE_CASE`, one name for the file and the environment.
- The `wallify.api.config` convention plugin (applied in `core:network`) reads the values at build time and generates
  `ApiBuildConfig` in `core/network/build/generated/apiConfig`. The file is in `build/`, it does not get into git. The
  same for Android and Desktop.
- Environment variables are needed at build time, not at run time: for Desktop set them in the Run Configuration of the
  Gradle task or in `local.properties`.
- After changing values, rebuild the project: the `generateApiConfig` task updates the constants.
- Read order: `local.properties` first, then the environment.

## User sign-in

Sign-in goes through the system browser, so both return addresses must be added to the Redirect URI list of the
application on the backend's site (one per line), otherwise authorization ends with an error:

```
wallify://oauth/callback
http://127.0.0.1:38721/oauth/callback
```

The first one is received by Android (a link to `MainActivity`), the second by Desktop (a temporary server on the
loopback interface, the port is set in `JvmAuthBrowser`). If you change the address or port in code, change the list
there too. Keep the port below 49152: from there on the system hands ports out itself, and Windows reserves whole
blocks of them. No server of our own is needed for sign-in. We request only the permissions that screens use
(`OAUTH_SCOPES` in `AuthApi`): a new action needs a new permission, add it together with that action, and signed-in
users will have to sign in again.

Every sign-in sends its own random `state`, and an answer without the same `state` is dropped while the wait goes on:
any page or app can open the return address with somebody else's code
([Android: insecure API usage](https://developer.android.com/privacy-and-security/risks/insecure-api-usage)).

## Where everything specific to the backend lives

`core:network`: `apiNetworkConfig` (address, names and values of static headers), API classes and request and response
models. The rest of the code does not depend on a particular backend (`architecture/data.md` § Network).