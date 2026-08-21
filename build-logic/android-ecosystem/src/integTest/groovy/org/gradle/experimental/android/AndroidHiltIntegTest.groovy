package org.gradle.experimental.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class AndroidHiltIntegTest extends AbstractAndroidEcosystemTest {

    def "hilt annotated application compiles through ksp"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              hilt {}
            }
            ''')
        writeHiltSources()

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
        // The schema default (enableAggregatingTask true) reaches the hilt plugin.
        result.task(":app:hiltAggregateDepsDebug").outcome == SUCCESS
        // KSP actually processed the hilt annotations.
        findClassFile("app", "Hilt_MainApplication") != null
    }

    def "disabling the aggregating task falls back to classpath aggregation"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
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
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
        result.task(":app:hiltAggregateDepsDebug") == null
        // The non-aggregating path still processes the hilt annotations.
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
