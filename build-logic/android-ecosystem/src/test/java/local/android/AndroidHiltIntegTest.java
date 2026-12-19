package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The setup of Hilt in a project that activates {@code hilt}, with and without the aggregating task. See
 * {@code HiltReaction}.
 */
class AndroidHiltIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void hilt_annotated_application_compiles_through_ksp() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              hilt {}
            }
            """);
        writeHiltSources();

        // when
        var result = succeeds(":app:hiltJavaCompileDebug");

        // then
        assertTaskOutcome(result, ":app:hiltJavaCompileDebug", SUCCESS);
        // With the schema default of `enableAggregatingTask`, the Hilt plugin registers its aggregating task.
        assertTaskOutcome(result, ":app:hiltAggregateDepsDebug", SUCCESS);
        // The Hilt compiler generated this class, through Kotlin Symbol Processing.
        assertNotNull(findClassFile("app", "Hilt_MainApplication"));
    }

    @Test
    void disabling_the_aggregating_task_falls_back_to_classpath_aggregation() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              hilt {
                enableAggregatingTask false
              }
            }
            """);
        writeHiltSources();

        // when
        var result = succeeds(":app:compileDebugJavaWithJavac");

        // then
        assertTaskOutcome(result, ":app:compileDebugJavaWithJavac", SUCCESS);
        assertTaskNotRun(result, ":app:hiltAggregateDepsDebug");
        // Without the aggregating task, the Hilt compiler still generates this class.
        assertNotNull(findClassFile("app", "Hilt_MainApplication"));
    }

    private void writeHiltSources() {
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/kotlin/org/example/app/MainApplication.kt", """
            package org.example.app

            import android.app.Application
            import dagger.hilt.android.HiltAndroidApp

            @HiltAndroidApp
            class MainApplication : Application()
            """);
        file("app/src/main/kotlin/org/example/app/GreetingService.kt", """
            package org.example.app

            import javax.inject.Inject

            class GreetingService @Inject constructor() {
                fun greet(): String = "injected hello"
            }
            """);
    }
}
