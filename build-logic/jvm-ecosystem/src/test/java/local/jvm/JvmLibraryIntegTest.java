package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The targets of a {@code jvmLibrary}: their compilation against {@code src/common/java}, their dependencies and
 * their test suites ({@link MultiTargetSupport}).
 */
class JvmLibraryIntegTest extends AbstractEcosystemTest {

    @Test
    void builds_every_target_from_common_sources() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            jvmLibrary {
              targets [
                17: {},
                21: {}
              ]
            }
            """);
        file("lib/src/common/java/org/example/Shared.java", """
            package org.example;

            public class Shared {
                public static String greet() {
                    return "hello";
                }
            }
            """);
        file("lib/src/java17/java/org/example/Seventeen.java", """
            package org.example;

            public class Seventeen {
                String s = Shared.greet();
            }
            """);
        file("lib/src/java21/java/org/example/TwentyOne.java", """
            package org.example;

            public class TwentyOne {
                String s = Shared.greet();
            }
            """);

        // when
        var result = succeeds(":lib:assemble");

        // then
        assertTaskOutcome(result, ":lib:compileJava", SUCCESS);
        assertTaskOutcome(result, ":lib:compileJava17Java", SUCCESS);
        assertTaskOutcome(result, ":lib:compileJava21Java", SUCCESS);
    }

    @Test
    void per_target_dependencies_land_on_the_target_classpath() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            jvmLibrary {
              dependencies {
                implementation ["org.apache.commons:commons-lang3:3.14.0"]
              }
              targets [
                17: {},
                21: {
                  dependencies {
                    implementation ["org.apache.commons:commons-text:1.11.0"]
                  }
                }
              ]
            }
            """);

        // when
        var java21 = succeeds(":lib:dependencies", "--configuration", "java21CompileClasspath");

        // then
        assertOutputContains(java21, "org.apache.commons:commons-text:1.11.0");
        assertOutputContains(java21, "org.apache.commons:commons-lang3:3.14.0"); // a dependency of the component

        // when
        var java17 = succeeds(":lib:dependencies", "--configuration", "java17CompileClasspath");

        // then
        assertOutputDoesNotContain(java17, "org.apache.commons:commons-text"); // a dependency of version 21 only
    }

    @Test
    void per_target_test_suites_run_on_the_target_toolchain() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            jvmLibrary {
              targets [
                17: {},
                21: {
                  testing {
                    suites [
                      test: {}
                    ]
                  }
                }
              ]
            }
            """);
        file("lib/src/common/java/org/example/Shared.java", """
            package org.example;

            public class Shared {
                public static int value() {
                    return 42;
                }
            }
            """);
        file("lib/src/testJava21/java/org/example/TargetTest.java", """
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class TargetTest {
                @Test
                void runsOnTheTargetJvm() {
                    assertEquals(21, Runtime.version().feature());
                    assertEquals(42, Shared.value());
                }
            }
            """);

        // when
        var result = succeeds(":lib:testJava21");

        // then
        assertTaskOutcome(result, ":lib:testJava21", SUCCESS);
    }
}
