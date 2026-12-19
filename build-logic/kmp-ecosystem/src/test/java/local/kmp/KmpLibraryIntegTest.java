package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SKIPPED;
import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The targets of a Kotlin Multiplatform library, which {@code KotlinLibraryReaction} and the trait reaction of
 * {@code HasKotlinLanguageVersion} configure.
 */
class KmpLibraryIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void jvm_target_compiles_common_and_jvm_sources() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 17
                }
              }
            }
            """);
        file("lib/src/commonMain/kotlin/org/example/Shared.kt", """
            package org.example

            class Shared {
                fun value(): Int = 42
            }
            """);
        file("lib/src/jvmMain/kotlin/org/example/JvmOnly.kt", """
            package org.example

            class JvmOnly {
                fun shared(): Int = Shared().value()
            }
            """);

        // when
        var result = succeeds(":lib:compileKotlinJvm");

        // then
        assertTaskOutcome(result, ":lib:compileKotlinJvm", SUCCESS);
    }

    @Test
    void jdk_version_pins_the_jvm_bytecode_target() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 11
                }
              }
            }
            """);
        file("lib/src/commonMain/kotlin/org/example/Shared.kt", """
            package org.example

            class Shared {
                fun value(): Int = 42
            }
            """);

        // when
        succeeds(":lib:compileKotlinJvm");

        // then
        var classFile = projectDir.resolve("lib/build/classes/kotlin/jvm/main/org/example/Shared.class").toFile();
        assertEquals(55, classFileMajorVersion(classFile)); // the major version of a Java 11 class file
    }

    @Test
    void language_version_reaches_the_kotlin_compilation() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              languageVersion "2.0"
              targets {
                jvm {}
              }
            }
            """);
        file("lib/src/commonMain/kotlin/org/example/Shared.kt", """
            package org.example

            class Shared {
                fun value(): Int = 42
            }
            """);

        // when
        var result = succeeds(":lib:compileKotlinJvm");

        // then
        // A warning that language version 2.0 is deprecated shows that the compilation uses it.
        assertOutputContains(result, "Language version 2.0 is deprecated");
        assertTaskOutcome(result, ":lib:compileKotlinJvm", SUCCESS);
    }

    @Test
    void node_and_native_targets_register_their_tasks_and_receive_their_dependencies() {
        // given
        // The node target applies the npm resolver of the Kotlin Gradle plugin, which reads the plugins of the root
        // project. With isolated projects, that read fails the build.
        isolatedProjects = false;
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {}
                nodeJs {
                  dependencies {
                    implementation ["org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3"]
                  }
                }
                macOsArm64 {
                  dependencies {
                    implementation ["com.squareup.okio:okio:3.9.1"]
                  }
                }
              }
            }
            """);

        // when
        var tasks = succeeds(":lib:tasks", "--all");

        // then
        assertOutputContains(tasks, "compileKotlinNodeJs");
        assertOutputContains(tasks, "compileKotlinMacOsArm64");

        // when
        // The test lists declared configurations, since Gradle lists those without a JS or native toolchain.
        var nodeDeps = succeeds(":lib:dependencies", "--configuration", "nodeJsMainImplementation");
        var nativeDeps = succeeds(":lib:dependencies", "--configuration", "macOsArm64MainImplementation");

        // then
        assertOutputContains(nodeDeps, "org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3");
        assertOutputContains(nativeDeps, "com.squareup.okio:okio:3.9.1");
    }

    @Test
    void jvmRun_of_a_library_is_disabled() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 17
                }
              }
            }
            """);

        // when
        var result = succeeds(":lib:jvmRun");

        // then
        assertTaskOutcome(result, ":lib:jvmRun", SKIPPED);
    }
}
