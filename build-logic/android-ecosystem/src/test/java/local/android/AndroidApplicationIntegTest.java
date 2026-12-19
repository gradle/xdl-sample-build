package local.android;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The configuration of an Android application from an {@code androidApplication} block, checked on the build of its
 * APK. See {@code AndroidApplicationReaction}.
 */
class AndroidApplicationIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void debug_apk_assembles_with_application_identity() throws IOException {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              targetSdk 36
              applicationId "org.example.app.identity"
              versionName "2.5.0"
              versionCode 25
            }
            """);
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/kotlin/org/example/app/Main.kt", """
            package org.example.app

            class Main
            """);

        // when
        var result = succeeds(":app:assembleDebug");

        // then
        assertTaskOutcome(result, ":app:assembleDebug", SUCCESS);

        // and
        var metadata = Files.readString(projectDir.resolve("app/build/outputs/apk/debug/output-metadata.json"));
        assertTrue(metadata.contains("\"applicationId\": \"org.example.app.identity\""), metadata);
        assertTrue(metadata.contains("\"versionName\": \"2.5.0\""), metadata);
        assertTrue(metadata.contains("\"versionCode\": 25"), metadata);
    }

    @Test
    void release_build_runs_R8_when_minify_is_enabled_with_proguard_files() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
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
            """);
        file("app/proguard-rules.pro", "-keep class org.example.app.Keep { *; }\n");
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/kotlin/org/example/app/Keep.kt", """
            package org.example.app

            class Keep {
                fun kept(): Int = 1
            }
            """);

        // when
        var result = succeeds(":app:assembleRelease");

        // then
        assertTaskOutcome(result, ":app:minifyReleaseWithR8", SUCCESS);
        assertTaskOutcome(result, ":app:assembleRelease", SUCCESS);
    }

    @Test
    void view_binding_generates_binding_classes() {
        // given
        writeAndroidDefaultSettings("app");
        file("app/build.gradle.xdl", """
            androidApplication {
              namespace "org.example.app"
              compileSdk 36
              applicationId "org.example.app"
              viewBinding {
                enabled true
              }
            }
            """);
        file("app/src/main/AndroidManifest.xml", """
            <manifest>
                <application/>
            </manifest>
            """);
        file("app/src/main/res/layout/main_activity.xml", """
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:layout_width="match_parent"
                android:layout_height="match_parent">
                <TextView
                    android:id="@+id/greeting"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"/>
            </LinearLayout>
            """);
        file("app/src/main/kotlin/org/example/app/UsesBinding.kt", """
            package org.example.app

            import org.example.app.databinding.MainActivityBinding

            class UsesBinding {
                fun greetingText(binding: MainActivityBinding): CharSequence =
                    binding.greeting.text
            }
            """);

        // when
        var result = succeeds(":app:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":app:compileDebugKotlin", SUCCESS);
    }
}
