package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Smoke: proves the plugin resolves from the composite, KGP runs on the xdcl
 * distribution, the shared trait reactions bind from this plugin's descriptor,
 * and eager KMP wiring works in the restricted reaction context.
 */
class KmpSmokeIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "kotlin jvm library compiles with only the kmp ecosystem applied"() {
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

        when:
        def result = succeeds(":lib:compileKotlin")

        then:
        result.task(":lib:compileKotlin").outcome == SUCCESS
    }

    def "kmp jvm target compiles common code and receives eagerly wired dependencies"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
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
        deps.output.contains("org.apache.commons:commons-lang3:3.14.0") // commonMain reaches the jvm target
        deps.output.contains("org.apache.commons:commons-text:1.11.0")  // per-target dependency
    }
}
