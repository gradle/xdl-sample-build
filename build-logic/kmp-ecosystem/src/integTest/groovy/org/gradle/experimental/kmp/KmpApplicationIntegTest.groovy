package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

class KmpApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "jvmRun executes the main class"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdcl", '''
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
        file("app/build.gradle.xdcl", '''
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
        result.output.contains("kmp jvm main running") // runAll pulled in jvmRun
    }

    def "native target registers an executable with the entry point"() {
        given:
        writeSettings(["app"])
        file("app/build.gradle.xdcl", '''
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
        // Config-only: task registration proves the executable binary exists with
        // its run/link tasks — no Kotlin/Native toolchain download.
        def result = succeeds(":app:tasks", "--all")

        then:
        result.output.contains("linkDebugExecutableMacOsArm64")
        result.output.contains("runDebugExecutableMacOsArm64")
        result.output.contains("runAll")
    }
}
