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
              compose {
                enabled true
              }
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
}
