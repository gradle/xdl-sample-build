package org.gradle.experimental.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Smoke: proves AGP runs on the xdcl distribution, built-in Kotlin compiles
 * Kotlin sources without kotlin-android, and the plugin resolves from the
 * composite.
 */
class AndroidSmokeIntegTest extends AbstractAndroidEcosystemTest {

    def "android library with built-in kotlin assembles a debug aar"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              jdkVersion 17
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", '''
            package org.example.lib

            class Greeting {
                fun greet(): String = "hello android"
            }
            ''')

        when:
        def result = succeeds(":lib:assembleDebug")

        then:
        result.task(":lib:assembleDebug").outcome == SUCCESS
        projectDir.resolve("lib/build/outputs/aar").toFile().listFiles()
                .any { it.name.endsWith(".aar") }
    }
}
