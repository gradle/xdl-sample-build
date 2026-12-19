package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The build of an instrumented test APK from an {@code androidTest} block, against a target application. See
 * {@code AndroidTestReaction}.
 */
class AndroidTestModuleIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void androidTest_module_assembles_an_instrumented_apk_against_the_target_application() {
        // given
        writeAndroidDefaultSettings("app", "app-test");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
            }
            """);
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/kotlin/org/example/app/Main.kt", """
            package org.example.app

            class Main {
                fun value(): Int = 42
            }
            """);
        file("app-test/build.gradle.xdl", """
            androidTest {
              namespace "org.example.app.test"
              compileSdk 36
              jdkVersion 17
              targetProjectPath ":app"
              dependencies {
                implementation ["junit:junit:4.13.2"]
              }
            }
            """);
        file("app-test/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app-test/src/main/kotlin/org/example/app/test/SmokeInstrumentedTest.kt", """
            package org.example.app.test

            import org.junit.Assert.assertEquals
            import org.junit.Test

            class SmokeInstrumentedTest {
                @Test
                fun instrumentationScaffoldCompiles() {
                    assertEquals(4, 2 + 2)
                }
            }
            """);

        // when
        var result = succeeds(":app-test:assembleDebug");

        // then
        assertTaskOutcome(result, ":app-test:assembleDebug", SUCCESS);
        assertTrue(filesIn("app-test/build/outputs/apk/debug").stream().anyMatch(file -> file.getName().endsWith(".apk")),
            "an APK in app-test/build/outputs/apk/debug");
    }
}
