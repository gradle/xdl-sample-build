# Acme Store

Acme Store is a sample Gradle build. It shows local experimental XDL ecosystem plugins in
[`build-logic/`](build-logic/) applied on the build of a product for several platforms.

Outside `build-logic/`, XDL files configure the build: `settings.gradle.xdl` and the `build.gradle.xdl` of each
project. The projects have no production sources, because the subject of this sample is the build.

The build models an e-commerce platform with four subsystems:

- `shared/`: the libraries that the backend and the clients share. The domain model and the money types are in
  Kotlin Multiplatform, the API contract in Kotlin/JVM, and the utility and logging libraries in Java.
- `server/`: the backend, with Kotlin services on Ktor (catalog, orders) and Java services (payments, inventory).
  Gradle builds the gateway and the security library for several Java versions. The platform libraries are for
  persistence, with HikariCP and jOOQ, and for messaging, with Kafka. The search is a Kotlin library.
- `mobile/`: the Android app. It has a Compose application with Hilt, feature projects (catalog, checkout) and a
  design system. Its data layer uses Room and DataStore. Its network layer uses Retrofit and OkHttp. A separate
  project holds the instrumented tests.
- `tools/`: an admin CLI in Kotlin Multiplatform, and a load generator that Gradle builds for several Java versions.

The settings file applies the three ecosystem plugins, `local.jvm-ecosystem`, `local.kmp-ecosystem` and
`local.android-ecosystem`. It sets defaults for all the projects, such as the Java version, the Android SDK levels,
the group, the version and the Checkstyle version. It also defines presets, which are named bundles of configuration
that a project can use.

The plugin IDs and the schema packages start with `local.`, because the plugins belong to this build and are not
published.

## Requirements

- The Gradle wrapper of this repository, which runs a Gradle distribution that ships XDL.
- Java 8 or later, to start the wrapper. Gradle downloads the JDKs that the build needs and that are not installed.
- An Android SDK with platform 36. The Android Gradle Plugin finds it through `ANDROID_HOME` or `local.properties`.

## Building

To build all the projects:

```
./gradlew build
```

To test the ecosystem plugins:

```
./gradlew :build-logic:check
```

## License

[Apache License 2.0](LICENSE).
