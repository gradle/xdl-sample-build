package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The setup of Jetpack Compose in a project that activates {@code compose}, with the options of the Compose compiler.
 * See {@code ComposeReaction}.
 */
class AndroidComposeIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void composable_function_compiles_with_compose_enabled() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {}
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            """);
        writeComposeSources();

        // when
        var result = succeeds(":app:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":app:compileDebugKotlin", SUCCESS);
    }

    @Test
    void compose_compiler_writes_metrics_and_reports_to_the_declared_destinations() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                metricsDestination "build/compose-metrics"
                reportsDestination "build/compose-reports"
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            """);
        writeComposeSources();

        // when
        var result = succeeds(":app:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":app:compileDebugKotlin", SUCCESS);
        assertFalse(filesIn("app/build/compose-metrics").isEmpty(), "Compose metrics in app/build/compose-metrics");
        assertFalse(filesIn("app/build/compose-reports").isEmpty(), "Compose reports in app/build/compose-reports");
    }

    @Test
    void compose_compiler_accepts_stability_configuration_and_feature_flags() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                stabilityConfigurationFile "compose-stability.conf"
                strongSkipping false
                nonSkippingGroupOptimization true
                includeSourceInformation false
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            """);
        // The Compose compiler parses this file, and fails the build when the file is invalid.
        file("app/compose-stability.conf", """
            // Treat all classes of an external package as stable.
            org.example.thirdparty.*
            """);
        writeComposeSources();

        // when
        var result = succeeds(":app:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":app:compileDebugKotlin", SUCCESS);
    }

    private void writeComposeSources() {
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/kotlin/org/example/app/Greeting.kt", """
            package org.example.app

            import androidx.compose.runtime.Composable

            @Composable
            fun Greeting(name: String) {
                // Composition only; rendering needs no host here.
            }
            """);
    }
}
