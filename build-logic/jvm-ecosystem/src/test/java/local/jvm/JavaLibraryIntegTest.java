package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The build of a {@code javaLibrary}: the JUnit Jupiter default of its tests, the toolchain of its
 * {@code javaVersion}, and the dependencies that its consumers compile against.
 */
class JavaLibraryIntegTest extends AbstractEcosystemTest {

    @Test
    void tests_run_with_junit_jupiter_by_default() {
        // given
        // The script and the defaults of the settings write no `testing` block; see
        // `JvmSupport.useJUnitJupiterByDefault` in `:common`.
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {}
            """);
        file("lib/src/main/java/org/example/Thing.java", """
            package org.example;

            public class Thing {
                public static int one() {
                    return 1;
                }
            }
            """);
        file("lib/src/test/java/org/example/ThingTest.java", """
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class ThingTest {
                @Test
                void one() {
                    assertEquals(1, Thing.one());
                }
            }
            """);

        // when
        var result = succeeds(":lib:test");

        // then
        assertTaskOutcome(result, ":lib:test", SUCCESS);
    }

    @Test
    void a_custom_test_suite_runs_against_the_main_classes_when_it_lists_the_project() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              testing {
                suites [
                  integTest: {
                    dependencies {
                      implementation [{ project ":lib" }]
                    }
                  },
                ]
              }
            }
            """);
        file("lib/src/main/java/org/example/Thing.java", """
            package org.example;

            public class Thing {
                public static int one() {
                    return 1;
                }
            }
            """);
        file("lib/src/integTest/java/org/example/ThingIntegTest.java", """
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class ThingIntegTest {
                @Test
                void one() {
                    assertEquals(1, Thing.one());
                }
            }
            """);

        // when
        var result = succeeds(":lib:integTest");

        // then
        assertTaskOutcome(result, ":lib:integTest", SUCCESS);
    }

    @Test
    void java_version_in_script_overrides_settings_default_and_selects_toolchain() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              javaVersion 21
            }
            """);
        file("lib/src/test/java/org/example/JavaVersionTest.java", """
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class JavaVersionTest {
                @Test
                void runsOnConfiguredToolchain() {
                    assertEquals(21, Runtime.version().feature());
                }
            }
            """);

        // when
        var result = succeeds(":lib:test");

        // then
        assertTaskOutcome(result, ":lib:test", SUCCESS);
    }

    @Test
    void api_dependencies_are_visible_to_consumers_and_implementation_is_not() {
        // given
        writeDefaultSettings("core", "util", "lib", "consumer");
        file("core/build.gradle.xdl", "javaLibrary {}\n");
        file("core/src/main/java/org/example/core/Core.java", """
            package org.example.core;

            public class Core {}
            """);
        file("util/build.gradle.xdl", "javaLibrary {}\n");
        file("util/src/main/java/org/example/util/Util.java", """
            package org.example.util;

            public class Util {}
            """);
        file("lib/build.gradle.xdl", """
            javaLibrary {
              dependencies {
                api [:core]
                implementation [:util]
              }
            }
            """);
        file("lib/src/main/java/org/example/lib/Lib.java", """
            package org.example.lib;

            import org.example.core.Core;
            import org.example.util.Util;

            public class Lib {
                public Core core() {
                    return new Core();
                }

                Util util() {
                    return new Util();
                }
            }
            """);
        file("consumer/build.gradle.xdl", """
            javaLibrary {
              dependencies {
                implementation [:lib]
              }
            }
            """);
        file("consumer/src/main/java/org/example/consumer/Consumer.java", """
            package org.example.consumer;

            import org.example.core.Core;
            import org.example.lib.Lib;

            public class Consumer {
                Core c = new Lib().core();
            }
            """);

        // when
        var result = succeeds(":consumer:compileJava");

        // then
        assertTaskOutcome(result, ":consumer:compileJava", SUCCESS);

        // when
        file("consumer/src/main/java/org/example/consumer/LeakyConsumer.java", """
            package org.example.consumer;

            import org.example.util.Util;

            public class LeakyConsumer {
                Util u = new Util();
            }
            """);
        var failure = fails(":consumer:compileJava");

        // then
        assertOutputContains(failure, "org.example.util");
    }
}
