# Acme Store

A demo Gradle build showing the experimental XDCL ecosystem plugins in
[`build-logic/`](build-logic/) configuring a realistic multi-platform product.
Every project in the build is declared entirely in XDCL (`settings.gradle.xdcl`,
`build.gradle.xdcl`) — there are no Groovy or Kotlin build scripts, and the
modules deliberately contain no production sources: the point of the build is
the build.

The product it models is an e-commerce platform with four subsystems:

- **`shared/`** — libraries used across the backend and clients: the domain
  model and money types (Kotlin Multiplatform), the REST API contract
  (Kotlin/JVM), and small Java utility and logging libraries.
- **`server/`** — the backend: Ktor-based Kotlin services (catalog, orders),
  plain Java services (payments, inventory), a multi-Java-version gateway and
  security library, plus platform libraries for persistence (HikariCP/jOOQ)
  and messaging (Kafka).
- **`mobile/`** — the Android app: a Compose application with Hilt, feature
  modules (catalog, checkout), a design system, Room/DataStore-backed data
  layer, Retrofit/OkHttp networking, and a standalone instrumented-test module.
- **`tools/`** — internal tooling: an admin CLI (Kotlin Multiplatform) and a
  load generator (multi-Java-version JVM application).

The settings file applies the three ecosystem plugins
(`org.gradle.experimental.jvm-ecosystem`, `kmp-ecosystem`, `android-ecosystem`),
supplies build-wide defaults (Java/JDK versions, Android SDK levels, group and
version, Checkstyle), and defines prefabs — named configuration bundles that
individual modules opt into.

## Requirements

- The checked-in Gradle wrapper (an XDCL-enabled Gradle distribution).
- JDK 17 and 21 (the multi-target modules build for both).
- An Android SDK with platform 36, located via `ANDROID_HOME` or
  `local.properties`.

## Building

```
./gradlew build
```
