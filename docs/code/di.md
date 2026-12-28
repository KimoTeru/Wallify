# DI: Koin Annotations

How to register dependencies and connect features. Koin 4 with annotations; the Koin Kotlin plugin
(`io.insert-koin.compiler.plugin`) builds and checks the graph at compile time, we do not use KSP for Koin.

Related: `code/presentation.md`, `architecture/layers.md`, `setup/gradle-conventions.md` § New module.

## Rules

1. Every Gradle module with bindings has one root class in the module's root package:

   ```kotlin
   @Module
   @Configuration
   @ComponentScan("org.kimoteru.wallify.core.data")
   class DataModule
   ```

   Without any of the three annotations the module's bindings do not get into the graph: the error shows up not at
   build time but at launch.
2. Write bindings with annotations on the classes themselves:
   - `@Factory` for screen logic (a new instance per screen; `instanceKeeper` manages its life) and for the repository
     of a screen;
   - `@Singleton` for repositories, managers, clients, everything not tied to a screen. Not `@Single`: `@Singleton` has
     the same parameters, and its name matches JSR-330.
3. A class that implements one interface is bound to it automatically:
   `@Singleton class XxxRepositoryImpl : XxxRepository`. Implementations are not exposed.
4. If a class cannot carry an annotation (a type from `core:common` and `core:domain`, a third-party library, it has to
   be built in code), the binding is a function inside a `@Module` class: `@Singleton fun json(): Json = Json { … }`.
   The function's parameters are supplied from the graph. The `core:domain` classes are registered this way, in
   `DataModule`: `domain` and `common` do not know about Koin.
5. Mark parameters that the caller passes (`parametersOf`) with `@InjectedParam` in the constructor, and the class
   itself with `@Factory`: `@Singleton` would remember the parameter of the first call (the scope of a closed screen)
   and give it to the following ones.
6. Do not pass values from the build and the environment (backend keys) into `startKoin`: they are generated into the
   `ApiBuildConfig` constants of the `core:network` module, and `NetworkModule` itself builds `ApiCredentials` and
   `NetworkConfig` from them (`setup/config-and-secrets.md`). Mark a type that comes into the graph from outside as a
   ready object with `@Provided` on the constructor parameter (narrowly: the parameter, not the class).
7. Do not add named bindings (`@Named`) without a reason: if two clients of one type are needed, a wrapper type is
   better (`DownloadHttpClient` is done this way).
8. Platform bindings are an annotation on the `actual` class or on a class in `androidMain` / `jvmMain`; the
   `@ComponentScan` of the module's root class picks it up. `expect fun platformXxxModule()` are not needed. `Context`
   comes from `androidContext()` and needs no `@Provided` in the graph check. Do not take a system object of one
   platform that has no annotation (`java.awt.Desktop`) statically in managers: a function of the `actual` module
   `PlatformSystemModule` provides it (`@Module expect class` in `commonMain`, `PlatformModule` connects it through
   `includes`; this is what the Koin Compiler Plugin guide for KMP advises), and the manager gets it in its
   constructor. If the object can throw on creation (`Desktop` without desktop support), the parameter is `Lazy<T>`:
   the object is taken only at the moment of the action, inside error handling, and the graph does not fail at startup.
9. Business code does not depend on Koin: classes get dependencies through the constructor. Annotations are allowed in
   `core:data`, `core:network`, `core:storage`, `core:database`, `core:datastore`, `core:platform`,
   `core:presentation` and `feature:*`; `core:common`, `core:model`, `core:domain` have none. `KoinComponent` is
   allowed in a screen's `Component` and `Logic` (the base classes already implement it).
10. When a binding must be created at app startup (for example, `SessionHeadersSynchronizer`):
    `@Singleton(createdAtStart = true)`.

## Start

- Every app has its own `@KoinApplication` class: `MainApplication` (Android) and `DesktopApp` (Desktop). Modules are
  not listed in it: all `@Module @Configuration` from the app's dependencies are found by themselves, and the whole
  graph is checked at compile time. `applyAppGraph()` in `build-logic` gives the app its dependencies on modules.
- Start is `startKoin<MainApplication> { … }` (import `org.koin.plugin.module.dsl.startKoin`). The block holds only
  what depends on the platform: on Android `androidContext(...)`.
- Desktop: `main` calls `startKoin<DesktopApp>()` before creating the root component.
- In `main()` before `application {}`, take a dependency needed outside composition and outside a component
  (`WindowStateRepository`: the window geometry is read once) with `KoinPlatform.getKoin().get<…>()` right after
  `startKoin`. Everywhere else use the constructor, without a service locator: otherwise dependencies are not visible
  in the signature and are not replaced in a test.

## Features

Reference: `feature/splash` (`presentation/components` for the logic, `XxxModule` in the package root):

```kotlin
@Module
@Configuration
@ComponentScan("org.kimoteru.wallify.feature.splash")
class SplashModule

@Factory
class SplashLogic : BaseLogic<…>()
```

- `XxxModule.kt` in the root of the feature package; mark the `Logic` itself with `@Factory`.
- `wallify.feature` applies the Koin plugin and `koin-annotations`. In an ordinary module it is
  `alias(libs.plugins.koinCompiler)` and `implementation(libs.koin.annotations)` in `build.gradle.kts`.
- Add a new module with bindings to `graphProjects` (`build-logic/.../AppGraph.kt`), otherwise the plugin does not see
  it.
- A `Logic` gets the repository of its screen through the constructor. `XxxScreenRepositoryImpl` is `@Factory internal`
  in the same module and gets the shared repositories of `core:domain`; Koin substitutes the implementations. A feature
  does not depend on `core:data`.

## Checks and errors

- A missing dependency, a wrong parameter type, a binding from the wrong scope are build errors with a `[KOIN-…]` code,
  not a crash at launch.
- The Kotlin version must be on the list verified by the plugin (`supported-kotlin-versions.txt` in the
  `koin-compiler-plugin` repository); when updating Kotlin, check the plugin too.
- We do not use: `koin-ksp-compiler`, the KSP plugin for Koin, `org.koin.ksp.generated.*` imports, manual
  `module { … }`, `factoryOf` / `singleOf` in module code and in the apps' `startKoin`.

## Tests

Pass a test's dependencies into the constructor by hand; do not start Koin in unit tests.