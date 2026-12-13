package local.kmp

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SKIPPED
import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The targets of a Kotlin Multiplatform library, which {@code KotlinLibraryReaction} and the trait reaction of
 * {@code HasKotlinLanguageVersion} configure.
 */
class KmpLibraryIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "jvm target compiles common and jvm sources"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
        file("lib/build.gradle.xdl", '''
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
        def classFile = projectDir.resolve("lib/build/classes/kotlin/jvm/main/org/example/Shared.class")
        def bytes = classFile.toFile().bytes
        (bytes[6] << 8 | (bytes[7] & 0xff)) == 55 // the major version of a Java 11 class file
    }

    def "language version reaches the kotlin compilation"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            kotlinLibrary {
              languageVersion "2.0"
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
        // A warning that language version 2.0 is deprecated shows that the compilation uses it.
        result.output.contains("Language version 2.0 is deprecated")
        result.task(":lib:compileKotlinJvm").outcome == SUCCESS
    }

    def "node and native targets register their tasks and receive their dependencies"() {
        given:
        // The node target applies the npm resolver of the Kotlin Gradle plugin, which reads the plugins of the root
        // project. With isolated projects, that read fails the build.
        isolatedProjects = false
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
        // The test lists declared configurations, since Gradle lists those without a JS or native toolchain.
        def nodeDeps = succeeds(":lib:dependencies", "--configuration", "nodeJsMainImplementation")
        def nativeDeps = succeeds(":lib:dependencies", "--configuration", "macOsArm64MainImplementation")

        then:
        nodeDeps.output.contains("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        nativeDeps.output.contains("com.squareup.okio:okio:3.9.1")
    }

    def "jvmRun of a library is disabled"() {
        given:
        writeSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            kotlinLibrary {
              targets {
                jvm {
                  jdkVersion 17
                }
              }
            }
            ''')

        when:
        def result = succeeds(":lib:jvmRun")

        then:
        result.task(":lib:jvmRun").outcome == SKIPPED
    }
}
