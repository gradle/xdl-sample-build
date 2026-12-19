package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * Core library desugaring in an Android library with no {@code coreLibraryDesugaring} block. See
 * {@code AndroidSupport}.
 */
class AndroidDesugaringIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void desugared_java_time_api_compiles_at_min_sdk_21() {
        // given
        writeAndroidDefaultSettings("lib");
        // The settings default sets `jdkVersion` to 17.
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              minSdk 21
            }
            """);
        file("lib/src/main/kotlin/org/example/lib/Clock.kt", """
            package org.example.lib

            import java.time.Instant

            class Clock {
                fun now(): Instant = Instant.now()
            }
            """);

        // when
        var result = succeeds(":lib:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":lib:compileDebugKotlin", SUCCESS);
    }
}
