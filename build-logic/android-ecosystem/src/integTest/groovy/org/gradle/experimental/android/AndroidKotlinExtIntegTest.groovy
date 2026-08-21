package org.gradle.experimental.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class AndroidKotlinExtIntegTest extends AbstractAndroidEcosystemTest {

    def "desugared java time api compiles at min sdk 21"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        // jdkVersion 17 > 8 -> desugaring auto-enables by convention; no block needed.
        file("lib/build.gradle.xdcl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              minSdk 21
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/Clock.kt", '''
            package org.example.lib

            import java.time.Instant

            class Clock {
                fun now(): Instant = Instant.now()
            }
            ''')

        when:
        def result = succeeds(":lib:assembleDebug")

        then:
        result.task(":lib:assembleDebug").outcome == SUCCESS
    }

    def "serializable class compiles with the serialization plugin"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              kotlinSerialization {
                enabled true
                jsonEnabled true
              }
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/Payload.kt", '''
            package org.example.lib

            import kotlinx.serialization.Serializable
            import kotlinx.serialization.json.Json
            import kotlinx.serialization.encodeToString

            @Serializable
            data class Payload(val id: Int, val name: String)

            fun encode(payload: Payload): String = Json.encodeToString(payload)
            ''')

        when:
        def result = succeeds(":lib:assembleDebug")

        then:
        result.task(":lib:assembleDebug").outcome == SUCCESS
    }

    def "composable function compiles with compose enabled"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {}
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Greeting.kt", '''
            package org.example.app

            import androidx.compose.runtime.Composable

            @Composable
            fun Greeting(name: String) {
                // Composition only; rendering needs no host here.
            }
            ''')

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
    }

    def "compose compiler writes metrics and reports to the declared destinations"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                metricsDestination "build/compose-metrics"
                reportsDestination "build/compose-reports"
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        writeComposeSources()

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
        // The destinations resolve against the project directory and receive output.
        projectDir.resolve("app/build/compose-metrics").toFile().listFiles()?.length > 0
        projectDir.resolve("app/build/compose-reports").toFile().listFiles()?.length > 0
    }

    def "compose compiler accepts stability configuration and feature flags"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                stabilityConfigurationFile "compose-stability.conf"
                strongSkipping false
                nonSkippingGroupOptimization true
                includeSourceInformation false
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        // Parsed by the compiler: an invalid file fails the build, so green is meaningful.
        file("app/compose-stability.conf", '''
            // Treat all classes of an external package as stable.
            org.example.thirdparty.*
            ''')
        writeComposeSources()

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
    }

    private void writeComposeSources() {
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Greeting.kt", '''
            package org.example.app

            import androidx.compose.runtime.Composable

            @Composable
            fun Greeting(name: String) {
                // Composition only; rendering needs no host here.
            }
            ''')
    }
}
