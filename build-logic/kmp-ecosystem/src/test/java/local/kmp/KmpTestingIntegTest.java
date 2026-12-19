package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The tests of the {@code jvm} target of a Kotlin Multiplatform component, which {@code KotlinSupport.linkJvmTesting}
 * configures.
 */
class KmpTestingIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void jvm_test_dependencies_run_junit_tests_in_jvmTest() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {
                  testing {
                    dependencies {
                      implementation ["org.junit.jupiter:junit-jupiter:5.11.4"]
                      runtimeOnly ["org.junit.platform:junit-platform-launcher:1.11.4"]
                    }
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
        file("lib/src/jvmTest/kotlin/org/example/SharedTest.kt", """
            package org.example

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class SharedTest {
                @Test
                fun sharedValue() {
                    assertEquals(42, Shared().value())
                }
            }
            """);

        // when
        var result = succeeds(":lib:jvmTest");

        // then
        assertTaskOutcome(result, ":lib:jvmTest", SUCCESS);
    }

    @Test
    void unit_test_suite_compiles_and_runs_from_its_conventional_source_root() {
        // given
        writeSettings("lib");
        file("lib/build.gradle.xdl", """
            kotlinLibrary {
              targets {
                jvm {
                  testing {
                    unitTest {
                      dependencies {
                        implementation ["org.junit.jupiter:junit-jupiter:5.11.4"]
                        runtimeOnly ["org.junit.platform:junit-platform-launcher:1.11.4"]
                      }
                    }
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
        file("lib/src/jvmUnitTest/org/example/SharedUnitTest.kt", """
            package org.example

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class SharedUnitTest {
                @Test
                fun sharedValue() {
                    assertEquals(42, Shared().value())
                }
            }
            """);

        // when
        // The test runs `jvmTest`, and not the task of the suite, to assert that `jvmTest` runs the suite too.
        var result = succeeds(":lib:jvmTest");

        // then
        assertTaskOutcome(result, ":lib:suiteUnitTestTest", SUCCESS);
    }

    @Test
    void functional_test_suite_honors_a_custom_source_root() {
        // given
        writeSettings("app");
        file("app/build.gradle.xdl", """
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                  testing {
                    functionalTest {
                      sourceRoot "src/e2e"
                      dependencies {
                        implementation ["org.junit.jupiter:junit-jupiter:5.11.4"]
                        runtimeOnly ["org.junit.platform:junit-platform-launcher:1.11.4"]
                      }
                    }
                  }
                }
              }
            }
            """);
        file("app/src/commonMain/kotlin/org/example/app/App.kt", """
            package org.example.app

            fun greeting(): String = "hello"

            fun main() {
                println(greeting())
            }
            """);
        file("app/src/e2e/org/example/app/GreetingFunctionalTest.kt", """
            package org.example.app

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class GreetingFunctionalTest {
                @Test
                fun greets() {
                    assertEquals("hello", greeting())
                }
            }
            """);

        // when
        var result = succeeds(":app:suiteFunctionalTestTest");

        // then
        assertTaskOutcome(result, ":app:suiteFunctionalTestTest", SUCCESS);
    }
}
