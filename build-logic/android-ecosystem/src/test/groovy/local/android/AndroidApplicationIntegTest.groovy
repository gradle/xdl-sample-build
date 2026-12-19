package local.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The configuration of an Android application from an {@code androidApplication} block, checked on the build of its
 * APK. See {@code AndroidApplicationReaction}.
 */
class AndroidApplicationIntegTest extends AbstractAndroidEcosystemTest {

    def "debug apk assembles with application identity"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              targetSdk 36
              applicationId "org.example.app.identity"
              versionName "2.5.0"
              versionCode 25
            }
            ''')
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Main.kt", '''
            package org.example.app

            class Main
            ''')

        when:
        def result = succeeds(":app:assembleDebug")

        then:
        result.task(":app:assembleDebug").outcome == SUCCESS

        and:
        def metadata = projectDir.resolve("app/build/outputs/apk/debug/output-metadata.json").toFile().text
        metadata.contains('"applicationId": "org.example.app.identity"')
        metadata.contains('"versionName": "2.5.0"')
        metadata.contains('"versionCode": 25')
    }

    def "release build runs R8 when minify is enabled with proguard files"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              buildTypes {
                release {
                  minify {
                    enabled true
                  }
                  defaultProguardFiles ["proguard-android-optimize.txt"]
                  proguardFiles ["proguard-rules.pro"]
                }
              }
            }
            ''')
        file("app/proguard-rules.pro", "-keep class org.example.app.Keep { *; }\n")
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/kotlin/org/example/app/Keep.kt", '''
            package org.example.app

            class Keep {
                fun kept(): Int = 1
            }
            ''')

        when:
        def result = succeeds(":app:assembleRelease")

        then:
        result.task(":app:minifyReleaseWithR8").outcome == SUCCESS
        result.task(":app:assembleRelease").outcome == SUCCESS
    }

    def "view binding generates binding classes"() {
        given:
        writeAndroidDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              viewBinding {
                enabled true
              }
            }
            ''')
        file("app/src/main/AndroidManifest.xml", '''
            <manifest>
                <application/>
            </manifest>
            ''')
        file("app/src/main/res/layout/main_activity.xml", '''
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
                <TextView
                    android:id="@+id/greeting"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"/>
            </LinearLayout>
            ''')
        file("app/src/main/kotlin/org/example/app/UsesBinding.kt", '''
            package org.example.app

            import org.example.app.databinding.MainActivityBinding

            class UsesBinding {
                fun greetingText(binding: MainActivityBinding): CharSequence =
                    binding.greeting.text
            }
            ''')

        when:
        def result = succeeds(":app:compileDebugKotlin")

        then:
        result.task(":app:compileDebugKotlin").outcome == SUCCESS
    }
}
