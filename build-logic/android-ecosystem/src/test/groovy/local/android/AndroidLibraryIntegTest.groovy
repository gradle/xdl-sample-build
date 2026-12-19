package local.android

import java.util.zip.ZipFile

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The configuration of an Android library from an {@code androidLibrary} block, checked on the build of its AAR and on
 * its unit tests. See {@code AndroidLibraryReaction}.
 */
class AndroidLibraryIntegTest extends AbstractAndroidEcosystemTest {

    def "unit tests run with declared dependencies"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              testing {
                dependencies {
                  implementation ["junit:junit:4.13.2"]
                }
              }
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", '''
            package org.example.lib

            class Greeting {
                fun greet(): String = "hello android"
            }
            ''')
        file("lib/src/test/kotlin/org/example/lib/GreetingTest.kt", '''
            package org.example.lib

            import org.junit.Assert.assertEquals
            import org.junit.Test

            class GreetingTest {
                @Test
                fun greets() {
                    assertEquals("hello android", Greeting().greet())
                }
            }
            ''')

        when:
        def result = succeeds(":lib:testDebugUnitTest")

        then:
        result.task(":lib:testDebugUnitTest").outcome == SUCCESS
    }

    def "build config flag generates the class"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              buildConfig true
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/UsesBuildConfig.kt", '''
            package org.example.lib

            class UsesBuildConfig {
                fun debuggable(): Boolean = BuildConfig.DEBUG
            }
            ''')

        when:
        def result = succeeds(":lib:compileDebugKotlin")

        then:
        result.task(":lib:compileDebugKotlin").outcome == SUCCESS
    }

    def "consumer proguard files reach the aar"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              consumerProguardFiles ["consumer-rules.pro"]
            }
            ''')
        file("lib/consumer-rules.pro", "-keep class org.example.lib.** { *; }\n")
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", '''
            package org.example.lib

            class Greeting
            ''')

        when:
        succeeds(":lib:assembleDebug")

        then:
        def aar = projectDir.resolve("lib/build/outputs/aar").toFile().listFiles()
                .find { it.name.endsWith(".aar") }
        new ZipFile(aar).withCloseable { zip ->
            zip.getEntry("proguard.txt") != null
        }
    }

    def "settings default supplies the jdk version to every project"() {
        given:
        // The build scripts omit `jdkVersion`, which only the settings default sets.
        writeAndroidDefaultSettings(["lib-a", "lib-b"])
        ["lib-a", "lib-b"].each { name ->
            file("${name}/build.gradle.xdl", """
                androidLibrary {
                  namespace "org.example.${name.replace('-', '')}"
                  compileSdk 36
                }
                """)
            file("${name}/src/main/kotlin/org/example/Thing.kt", '''
                package org.example

                class Thing
                ''')
        }

        when:
        def result = succeeds(":lib-a:assembleDebug", ":lib-b:assembleDebug")

        then:
        result.task(":lib-a:assembleDebug").outcome == SUCCESS
        result.task(":lib-b:assembleDebug").outcome == SUCCESS

        and:
        // `Thing` is a Kotlin class; see `AndroidSupport.linkAndroidSoftware` for its JVM target.
        classFileMajorVersion(findClassFile("lib-a", "Thing")) == 61
    }
}
