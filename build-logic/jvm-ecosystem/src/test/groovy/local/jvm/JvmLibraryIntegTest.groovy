package local.jvm

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The targets of a {@code jvmLibrary}: their compilation against {@code src/common/java}, their dependencies and
 * their test suites ({@link MultiTargetSupport}).
 */
class JvmLibraryIntegTest extends AbstractEcosystemTest {

    def "builds every target from common sources"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            jvmLibrary {
              targets [
                17: {},
                21: {}
              ]
            }
            ''')
        file("lib/src/common/java/org/example/Shared.java", '''
            package org.example;

            public class Shared {
                public static String greet() {
                    return "hello";
                }
            }
            ''')
        file("lib/src/java17/java/org/example/Seventeen.java", '''
            package org.example;

            public class Seventeen {
                String s = Shared.greet();
            }
            ''')
        file("lib/src/java21/java/org/example/TwentyOne.java", '''
            package org.example;

            public class TwentyOne {
                String s = Shared.greet();
            }
            ''')

        when:
        def result = succeeds(":lib:assemble")

        then:
        result.task(":lib:compileJava").outcome == SUCCESS
        result.task(":lib:compileJava17Java").outcome == SUCCESS
        result.task(":lib:compileJava21Java").outcome == SUCCESS
    }

    def "per-target dependencies land on the target classpath"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')

        when:
        def java21 = succeeds(":lib:dependencies", "--configuration", "java21CompileClasspath")

        then:
        java21.output.contains("org.apache.commons:commons-text:1.11.0")
        java21.output.contains("org.apache.commons:commons-lang3:3.14.0") // a dependency of the component

        when:
        def java17 = succeeds(":lib:dependencies", "--configuration", "java17CompileClasspath")

        then:
        !java17.output.contains("org.apache.commons:commons-text") // a dependency of version 21 only
    }

    def "per-target test suites run on the target toolchain"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')
        file("lib/src/common/java/org/example/Shared.java", '''
            package org.example;

            public class Shared {
                public static int value() {
                    return 42;
                }
            }
            ''')
        file("lib/src/testJava21/java/org/example/TargetTest.java", '''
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
            ''')

        when:
        def result = succeeds(":lib:testJava21")

        then:
        result.task(":lib:testJava21").outcome == SUCCESS
    }
}
