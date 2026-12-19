package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The configuration of a Java library and a Kotlin JVM library, in a build that applies the JVM and the Kotlin
 * Multiplatform ecosystem plugins. The plugin descriptors of both plugins bind the trait reactions of
 * {@code local.common}. Gradle registers each of these reactions once.
 */
class KmpEcosystemMixIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.jvm-ecosystem", "local.kmp-ecosystem");
    }

    @Test
    void applying_both_ecosystem_plugins_configures_a_java_and_a_kotlin_project_side_by_side() {
        // given
        writeDefaultSettings("java-lib", "kotlin-lib");
        file("java-lib/build.gradle.xdl", """
            javaLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
              }
            }
            """);
        file("java-lib/src/main/java/org/example/JavaThing.java", """
            package org.example;

            public class JavaThing {
                public String name() {
                    return "java";
                }
            }
            """);
        file("kotlin-lib/build.gradle.xdl", """
            kotlinJvmLibrary {
              dependencies {
                implementation [{ project ":java-lib" }]
              }
            }
            """);
        file("kotlin-lib/src/main/kotlin/org/example/KotlinThing.kt", """
            package org.example

            class KotlinThing {
                fun name(): String = JavaThing().name() + "+kotlin"
            }
            """);

        // when
        var result = succeeds(":java-lib:compileJava", ":kotlin-lib:compileKotlin");

        // then
        assertTaskOutcome(result, ":java-lib:compileJava", SUCCESS);
        assertTaskOutcome(result, ":kotlin-lib:compileKotlin", SUCCESS);

        // when
        var deps = succeeds(":java-lib:dependencies", "--configuration", "compileClasspath");

        // then
        assertOutputContains(deps, "org.apache.commons:commons-lang3:3.14.0");
    }
}
