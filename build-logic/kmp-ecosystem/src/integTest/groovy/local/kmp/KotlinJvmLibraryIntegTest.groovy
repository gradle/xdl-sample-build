package local.kmp

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The default test framework and the dependencies of a Kotlin JVM library, which {@code KotlinJvmLibraryReaction} and
 * the trait reactions of its root configure.
 */
class KotlinJvmLibraryIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "tests run with junit jupiter by default"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            kotlinJvmLibrary {}
            ''')
        file("lib/src/main/kotlin/org/example/Greeting.kt", '''
            package org.example

            class Greeting {
                fun greet(): String = "hello"
            }
            ''')
        file("lib/src/test/kotlin/org/example/GreetingTest.kt", '''
            package org.example

            import org.junit.jupiter.api.Test
            import org.junit.jupiter.api.Assertions.assertEquals

            class GreetingTest {
                @Test
                fun greets() {
                    assertEquals("hello", Greeting().greet())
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
        writeDefaultSettings(["lib", "consumer"])
        file("lib/build.gradle.xdl", '''
            kotlinJvmLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
                implementation ["org.apache.commons:commons-text:1.11.0"]
              }
            }
            ''')
        file("consumer/build.gradle.xdl", '''
            kotlinJvmLibrary {
              dependencies {
                implementation [:lib]
              }
            }
            ''')

        when:
        def result = succeeds(":consumer:dependencies", "--configuration", "compileClasspath")

        then:
        result.output.contains("org.apache.commons:commons-lang3:3.14.0")
        !result.output.contains("org.apache.commons:commons-text") // an `implementation` dependency of `lib`
    }
}
