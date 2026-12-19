package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The build of a minimal Android library on the XDL-enabled distribution, with the plugin under test from the test
 * repository. The built-in Kotlin of the Android Gradle Plugin compiles its Kotlin source, with no
 * {@code kotlin-android} plugin.
 */
class AndroidSmokeIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void android_library_with_built_in_kotlin_assembles_a_debug_aar() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              jdkVersion 17
            }
            """);
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", """
            package org.example.lib

            class Greeting {
                fun greet(): String = "hello android"
            }
            """);

        // when
        var result = succeeds(":lib:assembleDebug");

        // then
        assertTaskOutcome(result, ":lib:assembleDebug", SUCCESS);
        assertTrue(filesIn("lib/build/outputs/aar").stream().anyMatch(file -> file.getName().endsWith(".aar")),
            "an AAR in lib/build/outputs/aar");
    }
}
