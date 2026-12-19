package local.kmp

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The tests of the {@code jvm} target of a Kotlin Multiplatform component, which {@code KotlinSupport.linkJvmTesting}
 * configures.
 */
class KmpTestingIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "jvm test dependencies run junit tests in jvmTest"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')
        file("lib/src/commonMain/kotlin/org/example/Shared.kt", '''
            package org.example

            class Shared {
                fun value(): Int = 42
            }
            ''')
        file("lib/src/jvmTest/kotlin/org/example/SharedTest.kt", '''
            package org.example

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class SharedTest {
                @Test
                fun sharedValue() {
                    assertEquals(42, Shared().value())
                }
            }
            ''')

        when:
        def result = succeeds(":lib:jvmTest")

        then:
        result.task(":lib:jvmTest").outcome == SUCCESS
    }

    def "unit test suite compiles and runs from its conventional source root"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')
        file("lib/src/commonMain/kotlin/org/example/Shared.kt", '''
            package org.example

            class Shared {
                fun value(): Int = 42
            }
            ''')
        file("lib/src/jvmUnitTest/org/example/SharedUnitTest.kt", '''
            package org.example

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class SharedUnitTest {
                @Test
                fun sharedValue() {
                    assertEquals(42, Shared().value())
                }
            }
            ''')

        when:
        // The test runs `jvmTest`, and not the task of the suite, to assert that `jvmTest` runs the suite too.
        def result = succeeds(":lib:jvmTest")

        then:
        result.task(":lib:suiteUnitTestTest").outcome == SUCCESS
    }

    def "functional test suite honors a custom source root"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdl", '''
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
            ''')
        file("app/src/commonMain/kotlin/org/example/app/App.kt", '''
            package org.example.app

            fun greeting(): String = "hello"

            fun main() {
                println(greeting())
            }
            ''')
        file("app/src/e2e/org/example/app/GreetingFunctionalTest.kt", '''
            package org.example.app

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class GreetingFunctionalTest {
                @Test
                fun greets() {
                    assertEquals("hello", greeting())
                }
            }
            ''')

        when:
        def result = succeeds(":app:suiteFunctionalTestTest")

        then:
        result.task(":app:suiteFunctionalTestTest").outcome == SUCCESS
    }
}
