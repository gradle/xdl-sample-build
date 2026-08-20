package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class JavaLibraryIntegTest extends AbstractEcosystemTest {

    def "tests run with junit jupiter by default"() {
        given:
        // No testing block anywhere — the unconditional ecosystem convention supplies junit.
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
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

    def "java version in script overrides settings default and selects toolchain"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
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
        file("core/build.gradle.xdcl", "javaLibrary {}\n")
        file("core/src/main/java/org/example/core/Core.java", '''
            package org.example.core;

            public class Core {}
            ''')
        file("util/build.gradle.xdcl", "javaLibrary {}\n")
        file("util/src/main/java/org/example/util/Util.java", '''
            package org.example.util;

            public class Util {}
            ''')
        file("lib/build.gradle.xdcl", '''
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
        file("consumer/build.gradle.xdcl", '''
            javaLibrary {
              dependencies {
                implementation [:lib]
              }
            }
            ''')
        // Sees Core (api of lib) but must not see Util (implementation of lib).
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
