package local.jvm

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The build of a {@code javaLibrary}: the JUnit Jupiter default of its tests, the toolchain of its
 * {@code javaVersion}, and the dependencies that its consumers compile against.
 */
class JavaLibraryIntegTest extends AbstractEcosystemTest {

    def "tests run with junit jupiter by default"() {
        given:
        // The script and the defaults of the settings write no `testing` block; see
        // `JvmSupport.useJUnitJupiterByDefault` in `:common`.
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            javaLibrary {}
            ''')
        file("lib/src/main/java/org/example/Thing.java", '''
            package org.example;

            public class Thing {
                public static int one() {
                    return 1;
                }
            }
            ''')
        file("lib/src/test/java/org/example/ThingTest.java", '''
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class ThingTest {
                @Test
                void one() {
                    assertEquals(1, Thing.one());
                }
            }
            ''')

        when:
        def result = succeeds(":lib:test")

        then:
        result.task(":lib:test").outcome == SUCCESS
    }

    def "a custom test suite runs against the main classes when it lists the project"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')
        file("lib/src/main/java/org/example/Thing.java", '''
            package org.example;

            public class Thing {
                public static int one() {
                    return 1;
                }
            }
            ''')
        file("lib/src/integTest/java/org/example/ThingIntegTest.java", '''
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class ThingIntegTest {
                @Test
                void one() {
                    assertEquals(1, Thing.one());
                }
            }
            ''')

        when:
        def result = succeeds(":lib:integTest")

        then:
        result.task(":lib:integTest").outcome == SUCCESS
    }

    def "java version in script overrides settings default and selects toolchain"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            javaLibrary {
              javaVersion 21
            }
            ''')
        file("lib/src/test/java/org/example/JavaVersionTest.java", '''
            package org.example;

            import org.junit.jupiter.api.Test;
            import static org.junit.jupiter.api.Assertions.assertEquals;

            class JavaVersionTest {
                @Test
                void runsOnConfiguredToolchain() {
                    assertEquals(21, Runtime.version().feature());
                }
            }
            ''')

        when:
        def result = succeeds(":lib:test")

        then:
        result.task(":lib:test").outcome == SUCCESS
    }

    def "api dependencies are visible to consumers and implementation is not"() {
        given:
        writeDefaultSettings(["core", "util", "lib", "consumer"])
        file("core/build.gradle.xdl", "javaLibrary {}\n")
        file("core/src/main/java/org/example/core/Core.java", '''
            package org.example.core;

            public class Core {}
            ''')
        file("util/build.gradle.xdl", "javaLibrary {}\n")
        file("util/src/main/java/org/example/util/Util.java", '''
            package org.example.util;

            public class Util {}
            ''')
        file("lib/build.gradle.xdl", '''
            javaLibrary {
              dependencies {
                api [:core]
                implementation [:util]
              }
            }
            ''')
        file("lib/src/main/java/org/example/lib/Lib.java", '''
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
            ''')
        file("consumer/build.gradle.xdl", '''
            javaLibrary {
              dependencies {
                implementation [:lib]
              }
            }
            ''')
        file("consumer/src/main/java/org/example/consumer/Consumer.java", '''
            package org.example.consumer;

            import org.example.core.Core;
            import org.example.lib.Lib;

            public class Consumer {
                Core c = new Lib().core();
            }
            ''')

        when:
        def result = succeeds(":consumer:compileJava")

        then:
        result.task(":consumer:compileJava").outcome == SUCCESS

        when:
        file("consumer/src/main/java/org/example/consumer/LeakyConsumer.java", '''
            package org.example.consumer;

            import org.example.util.Util;

            public class LeakyConsumer {
                Util u = new Util();
            }
            ''')
        def failure = fails(":consumer:compileJava")

        then:
        failure.output.contains("org.example.util")
    }
}
