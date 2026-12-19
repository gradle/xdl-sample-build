package local.android;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipFile;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The configuration of an Android library from an {@code androidLibrary} block, checked on the build of its AAR and on
 * its unit tests. See {@code AndroidLibraryReaction}.
 */
class AndroidLibraryIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void unit_tests_run_with_declared_dependencies() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              testing {
                dependencies {
                  implementation ["junit:junit:4.13.2"]
                }
              }
            }
            """);
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", """
            package org.example.lib

            class Greeting {
                fun greet(): String = "hello android"
            }
            """);
        file("lib/src/test/kotlin/org/example/lib/GreetingTest.kt", """
            package org.example.lib

            import org.junit.Assert.assertEquals
            import org.junit.Test

            class GreetingTest {
                @Test
                fun greets() {
                    assertEquals("hello android", Greeting().greet())
                }
            }
            """);

        // when
        var result = succeeds(":lib:testDebugUnitTest");

        // then
        assertTaskOutcome(result, ":lib:testDebugUnitTest", SUCCESS);
    }

    @Test
    void build_config_flag_generates_the_class() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              buildConfig true
            }
            """);
        file("lib/src/main/kotlin/org/example/lib/UsesBuildConfig.kt", """
            package org.example.lib

            class UsesBuildConfig {
                fun debuggable(): Boolean = BuildConfig.DEBUG
            }
            """);

        // when
        var result = succeeds(":lib:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":lib:compileDebugKotlin", SUCCESS);
    }

    @Test
    void consumer_proguard_files_reach_the_aar() throws IOException {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              consumerProguardFiles ["consumer-rules.pro"]
            }
            """);
        file("lib/consumer-rules.pro", "-keep class org.example.lib.** { *; }\n");
        file("lib/src/main/kotlin/org/example/lib/Greeting.kt", """
            package org.example.lib

            class Greeting
            """);

        // when
        succeeds(":lib:assembleDebug");

        // then
        File aar = filesIn("lib/build/outputs/aar").stream()
            .filter(file -> file.getName().endsWith(".aar"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("no AAR under lib/build/outputs/aar"));
        try (var zip = new ZipFile(aar)) {
            assertNotNull(zip.getEntry("proguard.txt"), "proguard.txt in " + aar.getName());
        }
    }

    @Test
    void settings_default_supplies_the_jdk_version_to_every_project() {
        // given
        // The build scripts omit `jdkVersion`, which only the settings default sets.
        writeAndroidDefaultSettings("lib-a", "lib-b");
        for (String name : List.of("lib-a", "lib-b")) {
            file(name + "/build.gradle.xdl", """
                androidLibrary {
                  namespace "org.example.%s"
                  compileSdk 36
                }
                """.formatted(name.replace("-", "")));
            file(name + "/src/main/kotlin/org/example/Thing.kt", """
                package org.example

                class Thing
                """);
        }

        // when
        var result = succeeds(":lib-a:assembleDebug", ":lib-b:assembleDebug");

        // then
        assertTaskOutcome(result, ":lib-a:assembleDebug", SUCCESS);
        assertTaskOutcome(result, ":lib-b:assembleDebug", SUCCESS);

        // and
        // `Thing` is a Kotlin class; see `AndroidSupport.linkAndroidSoftware` for its JVM target.
        assertEquals(61, classFileMajorVersion(findClassFile("lib-a", "Thing")));
    }
}
