package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class KmpLibraryIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "jvm target compiles common and jvm sources"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 17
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
        file("lib/src/jvmMain/kotlin/org/example/JvmOnly.kt", '''
            package org.example

            class JvmOnly {
                fun shared(): Int = Shared().value()
            }
            ''')

        when:
        def result = succeeds(":lib:compileKotlinJvm")

        then:
        result.task(":lib:compileKotlinJvm").outcome == SUCCESS
    }

    def "jdk version pins the jvm bytecode target"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 11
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
        succeeds(":lib:compileKotlinJvm")

        then:
        // Class-file major version 55 = Java 11.
        def classFile = projectDir.resolve("lib/build/classes/kotlin/jvm/main/org/example/Shared.class")
        def bytes = classFile.toFile().bytes
        (bytes[6] << 8 | (bytes[7] & 0xff)) == 55
    }

    def "language version reaches the kotlin compilation"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            kotlinLibrary {
              languageVersion "1.9"
              targets {
                jvm {}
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
        def result = succeeds(":lib:compileKotlinJvm")

        then:
        // KGP warns about compiling with a deprecated language version — proof that 1.9 took effect.
        result.output.contains("1.9")
        result.task(":lib:compileKotlinJvm").outcome == SUCCESS
    }

    def "node and native targets register their tasks and receive their dependencies"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            kotlinLibrary {
              targets {
                jvm {}
                nodeJs {
                  dependencies {
                    implementation ["org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3"]
                  }
                }
                macOsArm64 {
                  dependencies {
                    implementation ["com.squareup.okio:okio:3.9.1"]
                  }
                }
              }
            }
            ''')

        when:
        def tasks = succeeds(":lib:tasks", "--all")

        then:
        tasks.output.contains("compileKotlinNodeJs")
        tasks.output.contains("compileKotlinMacOsArm64")

        when:
        // Declared-scope listing — no JS/native toolchain resolution needed.
        def nodeDeps = succeeds(":lib:dependencies", "--configuration", "nodeJsMainImplementation")
        def nativeDeps = succeeds(":lib:dependencies", "--configuration", "macOsArm64MainImplementation")

        then:
        nodeDeps.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        nativeDeps.output.contains("com.squareup.okio:okio:3.9.1")
    }
}
