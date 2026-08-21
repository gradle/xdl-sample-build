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
              hilt {
                enabled true
              }
            }
            ''')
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

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS
        // KSP actually processed the hilt annotations.
        findClassFile("app", "Hilt_MainApplication") != null
    }
}
