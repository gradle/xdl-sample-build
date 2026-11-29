package local.kmp

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The compilation of a Kotlin JVM library and of a Kotlin Multiplatform library, in a build that applies only this
 * plugin. The plugin descriptor of this plugin binds the trait reactions of {@code local.common}, which configure the
 * Kotlin JVM library.
 */
class KmpSmokeIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "kotlin jvm library compiles with only the kmp ecosystem applied"() {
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

        when:
        def result = succeeds(":lib:compileKotlin")

        then:
        result.task(":lib:compileKotlin").outcome == SUCCESS
    }

    def "kmp jvm target compiles common code and receives eagerly wired dependencies"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            kotlinLibrary {
              dependencies {
                implementation ["org.apache.commons:commons-lang3:3.14.0"]
              }
              targets {
                jvm {
                  dependencies {
                    implementation ["org.apache.commons:commons-text:1.11.0"]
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

        when:
        def compile = succeeds(":lib:compileKotlinJvm")

        then:
        compile.task(":lib:compileKotlinJvm").outcome == SUCCESS

        when:
        def deps = succeeds(":lib:dependencies", "--configuration", "jvmCompileClasspath")

        then:
        deps.output.contains("org.apache.commons:commons-lang3:3.14.0") // a dependency of `commonMain`
        deps.output.contains("org.apache.commons:commons-text:1.11.0")  // a dependency of the `jvm` target only
    }
}
