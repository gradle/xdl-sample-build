package local.kmp

import local.common.AbstractEcosystemTest

/**
 * The run tasks of a Kotlin Multiplatform application, which {@code KotlinApplicationReaction} configures.
 */
class KmpApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "jvmRun executes the main class"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdl", '''
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
              }
            }
            ''')
        file("app/src/commonMain/kotlin/org/example/app/App.kt", '''
            package org.example.app

            fun main() {
                println("kmp jvm main running")
            }
            ''')

        when:
        def result = succeeds(":app:jvmRun")

        then:
        result.output.contains("kmp jvm main running")
    }

    def "runAll aggregates the available run tasks"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdl", '''
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
              }
            }
            ''')
        file("app/src/commonMain/kotlin/org/example/app/App.kt", '''
            package org.example.app

            fun main() {
                println("kmp jvm main running")
            }
            ''')

        when:
        def result = succeeds(":app:runAll")

        then:
        result.output.contains("kmp jvm main running") // printed by `jvmRun`, which `runAll` runs
    }

    def "native target registers an executable with the entry point"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdl", '''
            kotlinApplication {
              targets {
                jvm {
                  mainClass "org.example.app.AppKt"
                }
                macOsArm64 {
                  entryPoint "org.example.app.main"
                }
              }
            }
            ''')
        file("app/src/commonMain/kotlin/org/example/app/App.kt", '''
            package org.example.app

            fun main() {
                println("kmp main running")
            }
            ''')

        when:
        // The test lists the tasks and builds nothing, so that Gradle downloads no Kotlin/Native toolchain.
        def result = succeeds(":app:tasks", "--all")

        then:
        result.output.contains("linkDebugExecutableMacOsArm64")
        result.output.contains("runDebugExecutableMacOsArm64")
        result.output.contains("runAll")
    }
}
