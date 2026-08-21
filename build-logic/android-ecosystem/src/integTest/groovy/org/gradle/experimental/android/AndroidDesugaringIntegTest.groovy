package org.gradle.experimental.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class AndroidDesugaringIntegTest extends AbstractAndroidEcosystemTest {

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
}
