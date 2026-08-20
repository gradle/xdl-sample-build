package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class KotlinJvmLibraryIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "tests run with junit jupiter by default"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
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
        file("lib/build.gradle.xdcl", '''
            kotlinJvmLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
                implementation ["org.apache.commons:commons-text:1.11.0"]
              }
            }
            ''')
        file("consumer/build.gradle.xdcl", '''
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
        !result.output.contains("org.apache.commons:commons-text") // implementation must not leak
    }
}
