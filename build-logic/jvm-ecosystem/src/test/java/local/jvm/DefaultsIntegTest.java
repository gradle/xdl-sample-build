package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The defaults of a {@code javaLibrary}: a default of the settings, and the default test suite of the ecosystem,
 * which a written {@code testing} block refines ({@link local.common.JvmSupport#useJUnitJupiterByDefault}).
 */
class DefaultsIntegTest extends AbstractEcosystemTest {

    @Test
    void settings_defaults_reach_every_project() {
        // given
        // `javaVersion` is a required property of `HasJavaTarget`, with no default in its schema.
        writeSettings(List.of("lib-a", "lib-b"), """
              defaults [
                HasJavaTarget { javaVersion 17 }
              ]""");
        file("lib-a/build.gradle.xdl", "javaLibrary {}\n");
        file("lib-a/src/main/java/org/example/A.java", "package org.example;\n\npublic class A {}\n");
        file("lib-b/build.gradle.xdl", "javaLibrary {}\n");
        file("lib-b/src/main/java/org/example/B.java", "package org.example;\n\npublic class B {}\n");

        // when
        var result = succeeds(":lib-a:compileJava", ":lib-b:compileJava");

        // then
        assertTaskOutcome(result, ":lib-a:compileJava", SUCCESS);
        assertTaskOutcome(result, ":lib-b:compileJava", SUCCESS);
    }

    @Test
    void written_testing_block_pins_the_junit_version() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              testing {
                suites [
                  test: {
                    junitJupiterVersion "5.10.2"
                    dependencies {
                      runtimeOnly ["org.slf4j:slf4j-simple:2.0.13"]
                    }
                  }
                ]
              }
            }
            """);

        // when
        var result = succeeds(":lib:dependencies", "--configuration", "testRuntimeClasspath");

        // then
        assertOutputContains(result, "org.junit.jupiter:junit-jupiter:5.10.2");
        assertOutputContains(result, "org.slf4j:slf4j-simple:2.0.13");
    }
}
