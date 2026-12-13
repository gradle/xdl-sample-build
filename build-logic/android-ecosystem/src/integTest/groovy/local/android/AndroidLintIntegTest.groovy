package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Android Lint on a library of JVM code from an {@code androidLint} block, in a build that applies the Kotlin
 * Multiplatform and the Android ecosystem plugins. See {@code AndroidLintReaction}.
 */
class AndroidLintIntegTest extends AbstractAndroidEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem', 'local.android-ecosystem']
    }

    def "the lint run of an android project analyzes a kotlin multiplatform library with androidLint"() {
        given:
        writeAndroidDefaultSettings(["android-lib", "shared"])
        file("shared/build.gradle.xdl", '''
            kotlinLibrary {
              targets {
                jvm {}
              }
              androidLint {}
            }
            ''')
        file("shared/src/commonMain/kotlin/org/example/shared/Price.kt", '''
            package org.example.shared

            class Price(val cents: Long)
            ''')
        file("android-lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.android"
              compileSdk 36
              dependencies {
                implementation [{ project ":shared" }]
              }
              lint {
                checkDependencies true
              }
            }
            ''')

        when:
        def result = succeeds(":android-lib:lintDebug")

        then:
        result.task(":shared:lintAnalyzeJvmMain").outcome == SUCCESS
        // Without the block, lint warns that it treats the library as an external dependency.
        !result.output.contains("Lint will treat :shared as an external dependency")
    }
}
