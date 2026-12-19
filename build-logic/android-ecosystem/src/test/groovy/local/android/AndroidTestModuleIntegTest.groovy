package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The build of an instrumented test APK from an {@code androidTest} block, against a target application. See
 * {@code AndroidTestReaction}.
 */
class AndroidTestModuleIntegTest extends AbstractAndroidEcosystemTest {

    def "androidTest module assembles an instrumented apk against the target application"() {
        given:
        writeAndroidDefaultSettings(["app", "app-test"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
            }
            ''')
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Main.kt", '''
            package org.example.app

            class Main {
                fun value(): Int = 42
            }
            ''')
        file("app-test/build.gradle.xdl", '''
            androidTest {
              namespace "org.example.app.test"
              compileSdk 36
              jdkVersion 17
              targetProjectPath ":app"
              dependencies {
                implementation ["junit:junit:4.13.2"]
              }
            }
            ''')
        file("app-test/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app-test/src/main/kotlin/org/example/app/test/SmokeInstrumentedTest.kt", '''
            package org.example.app.test

            import org.junit.Assert.assertEquals
            import org.junit.Test

            class SmokeInstrumentedTest {
                @Test
                fun instrumentationScaffoldCompiles() {
                    assertEquals(4, 2 + 2)
                }
            }
            ''')

        when:
        def result = succeeds(":app-test:assembleDebug")

        then:
        result.task(":app-test:assembleDebug").outcome == SUCCESS
        projectDir.resolve("app-test/build/outputs/apk/debug").toFile().listFiles()
                .any { it.name.endsWith(".apk") }
    }
}
