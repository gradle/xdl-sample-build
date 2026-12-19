package local.android;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * Android Lint on a library of JVM code from an {@code androidLint} block, in a build that applies the Kotlin
 * Multiplatform and the Android ecosystem plugins. See {@code AndroidLintReaction}.
 */
class AndroidLintIntegTest extends AbstractAndroidEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem", "local.android-ecosystem");
    }

    @Test
    void the_lint_run_of_an_android_project_analyzes_a_kotlin_multiplatform_library_with_androidLint() {
        // given
        writeAndroidDefaultSettings("android-lib", "shared");
        file("shared/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {}
              }
              androidLint {}
            }
            """);
        file("shared/src/commonMain/kotlin/org/example/shared/Price.kt", """
            package org.example.shared

            class Price(val cents: Long)
            """);
        file("android-lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.android"
              compileSdk 36
              dependencies {
                implementation [{ project ":shared" }]
              }
              lint {
                checkDependencies true
              }
            }
            """);

        // when
        var result = succeeds(":android-lib:lintDebug");

        // then
        assertTaskOutcome(result, ":shared:lintAnalyzeJvmMain", SUCCESS);
        // Without the block, lint warns that it treats the library as an external dependency.
        assertOutputDoesNotContain(result, "Lint will treat :shared as an external dependency");
    }
}
