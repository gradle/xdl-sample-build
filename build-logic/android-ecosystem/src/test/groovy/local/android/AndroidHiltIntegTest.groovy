package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The setup of Hilt in a project that activates {@code hilt}, with and without the aggregating task. See
 * {@code HiltReaction}.
 */
class AndroidHiltIntegTest extends AbstractAndroidEcosystemTest {

    def "hilt annotated application compiles through ksp"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              hilt {}
            }
            ''')
        writeHiltSources()

        when:
        def result = succeeds(":app:hiltJavaCompileDebug")

        then:
        result.task(":app:hiltJavaCompileDebug").outcome == SUCCESS
        // With the schema default of `enableAggregatingTask`, the Hilt plugin registers its aggregating task.
        result.task(":app:hiltAggregateDepsDebug").outcome == SUCCESS
        // The Hilt compiler generated this class, through Kotlin Symbol Processing.
        findClassFile("app", "Hilt_MainApplication") != null
    }

    def "disabling the aggregating task falls back to classpath aggregation"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              hilt {
                enableAggregatingTask false
              }
            }
            ''')
        writeHiltSources()

        when:
        def result = succeeds(":app:compileDebugJavaWithJavac")

        then:
        result.task(":app:compileDebugJavaWithJavac").outcome == SUCCESS
        result.task(":app:hiltAggregateDepsDebug") == null
        // Without the aggregating task, the Hilt compiler still generates this class.
        findClassFile("app", "Hilt_MainApplication") != null
    }

    private void writeHiltSources() {
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/MainApplication.kt", '''
            package org.example.app

            import android.app.Application
            import dagger.hilt.android.HiltAndroidApp

            @HiltAndroidApp
            class MainApplication : Application()
            ''')
        file("app/src/main/kotlin/org/example/app/GreetingService.kt", '''
            package org.example.app

            import javax.inject.Inject

            class GreetingService @Inject constructor() {
                fun greet(): String = "injected hello"
            }
            ''')
    }
}
