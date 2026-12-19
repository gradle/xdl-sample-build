package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Core library desugaring in an Android library with no {@code coreLibraryDesugaring} block. See
 * {@code AndroidSupport}.
 */
class AndroidDesugaringIntegTest extends AbstractAndroidEcosystemTest {

    def "desugared java time api compiles at min sdk 21"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        // The settings default sets `jdkVersion` to 17.
        file("lib/build.gradle.xdl", '''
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
        def result = succeeds(":lib:compileDebugKotlin")

        then:
        result.task(":lib:compileDebugKotlin").outcome == SUCCESS
    }
}
