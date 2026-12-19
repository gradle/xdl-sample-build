package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The build of a minimal Android library on the XDL-enabled distribution, with the plugin under test from the test
 * repository. The built-in Kotlin of the Android Gradle Plugin compiles its Kotlin source, with no
 * {@code kotlin-android} plugin.
 */
class AndroidSmokeIntegTest extends AbstractAndroidEcosystemTest {

    def "android library with built-in kotlin assembles a debug aar"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
