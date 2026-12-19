package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * The run tasks of a Kotlin Multiplatform application, which {@code KotlinApplicationReaction} configures.
 */
class KmpApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void jvmRun_executes_the_main_class() {
        // given
        writeSettings("app");
        file("app/build.gradle.xdl", """
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
              }
            }
            """);
        file("app/src/commonMain/kotlin/org/example/app/App.kt", """
            package org.example.app

            fun main() {
                println("kmp jvm main running")
            }
            """);

        // when
        var result = succeeds(":app:jvmRun");

        // then
        assertOutputContains(result, "kmp jvm main running");
    }

    @Test
    void runAll_aggregates_the_available_run_tasks() {
        // given
        writeSettings("app");
        file("app/build.gradle.xdl", """
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
              }
            }
            """);
        file("app/src/commonMain/kotlin/org/example/app/App.kt", """
            package org.example.app

            fun main() {
                println("kmp jvm main running")
            }
            """);

        // when
        var result = succeeds(":app:runAll");

        // then
        assertOutputContains(result, "kmp jvm main running"); // printed by `jvmRun`, which `runAll` runs
    }

    @Test
    void native_target_registers_an_executable_with_the_entry_point() {
        // given
        writeSettings("app");
        file("app/build.gradle.xdl", """
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
                macOsArm64 {
                  entryPoint "org.example.app.main"
                }
              }
            }
            """);
        file("app/src/commonMain/kotlin/org/example/app/App.kt", """
            package org.example.app

            fun main() {
                println("kmp main running")
            }
            """);

        // when
        // The test lists the tasks and builds nothing, so that Gradle downloads no Kotlin/Native toolchain.
        var result = succeeds(":app:tasks", "--all");

        // then
        assertOutputContains(result, "linkDebugExecutableMacOsArm64");
        assertOutputContains(result, "runDebugExecutableMacOsArm64");
        assertOutputContains(result, "runAll");
    }
}
