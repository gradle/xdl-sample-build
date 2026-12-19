package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The compilation of a Kotlin JVM library and of a Kotlin Multiplatform library, in a build that applies only this
 * plugin. The plugin descriptor of this plugin binds the trait reactions of {@code local.common}, which configure the
 * Kotlin JVM library.
 */
class KmpSmokeIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void kotlin_jvm_library_compiles_with_only_the_kmp_ecosystem_applied() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinJvmLibrary {}
            """);
        file("lib/src/main/kotlin/org/example/Greeting.kt", """
            package org.example

            class Greeting {
                fun greet(): String = "hello"
            }
            """);

        // when
        var result = succeeds(":lib:compileKotlin");

        // then
        assertTaskOutcome(result, ":lib:compileKotlin", SUCCESS);
    }

    @Test
    void kmp_jvm_target_compiles_common_code_and_receives_eagerly_wired_dependencies() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              dependencies {
                implementation ["org.apache.commons:commons-lang3:3.14.0"]
              }
              targets {
                jvm {
                  dependencies {
                    implementation ["org.apache.commons:commons-text:1.11.0"]
                  }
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
        var compile = succeeds(":lib:compileKotlinJvm");

        // then
        assertTaskOutcome(compile, ":lib:compileKotlinJvm", SUCCESS);

        // when
        var deps = succeeds(":lib:dependencies", "--configuration", "jvmCompileClasspath");

        // then
        assertOutputContains(deps, "org.apache.commons:commons-lang3:3.14.0"); // a dependency of `commonMain`
        assertOutputContains(deps, "org.apache.commons:commons-text:1.11.0");  // a dependency of the `jvm` target only
    }
}
