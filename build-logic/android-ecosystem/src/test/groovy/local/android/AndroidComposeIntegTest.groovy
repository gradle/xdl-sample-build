package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The setup of Jetpack Compose in a project that activates {@code compose}, with the options of the Compose compiler.
 * See {@code ComposeReaction}.
 */
class AndroidComposeIntegTest extends AbstractAndroidEcosystemTest {

    def "composable function compiles with compose enabled"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {}
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        writeComposeSources()

        when:
        def result = succeeds(":app:compileDebugKotlin")

        then:
        result.task(":app:compileDebugKotlin").outcome == SUCCESS
    }

    def "compose compiler writes metrics and reports to the declared destinations"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                metricsDestination "build/compose-metrics"
                reportsDestination "build/compose-reports"
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        writeComposeSources()

        when:
        def result = succeeds(":app:compileDebugKotlin")

        then:
        result.task(":app:compileDebugKotlin").outcome == SUCCESS
        projectDir.resolve("app/build/compose-metrics").toFile().listFiles()?.length > 0
        projectDir.resolve("app/build/compose-reports").toFile().listFiles()?.length > 0
    }

    def "compose compiler accepts stability configuration and feature flags"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              minSdk 23
              applicationId "org.example.app"
              compose {
                stabilityConfigurationFile "compose-stability.conf"
                strongSkipping false
                nonSkippingGroupOptimization true
                includeSourceInformation false
              }
              dependencies {
                implementation ["androidx.compose.runtime:runtime"]
              }
            }
            ''')
        // The Compose compiler parses this file, and fails the build when the file is invalid.
        file("app/compose-stability.conf", '''
            // Treat all classes of an external package as stable.
            org.example.thirdparty.*
            ''')
        writeComposeSources()

        when:
        def result = succeeds(":app:compileDebugKotlin")

        then:
        result.task(":app:compileDebugKotlin").outcome == SUCCESS
    }

    private void writeComposeSources() {
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Greeting.kt", '''
            package org.example.app

            import androidx.compose.runtime.Composable

            @Composable
            fun Greeting(name: String) {
                // Composition only; rendering needs no host here.
            }
            ''')
    }
}
