package local.android;

import org.junit.jupiter.api.Test;

/**
 * The configurations of the dependencies that an {@code androidLibrary} block declares for a build type and for lint
 * rules. See {@code AndroidSupport}.
 */
class AndroidBuildTypesIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void debug_and_release_receive_their_own_dependencies() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              buildTypes {
                debug {
                  dependencies {
                    implementation ["com.google.code.findbugs:jsr305:3.0.2"]
                  }
                }
                release {
                  dependencies {
                    implementation ["org.slf4j:slf4j-api:2.0.13"]
                  }
                }
              }
            }
            """);

        // when
        var debug = succeeds(":lib:dependencies", "--configuration", "debugCompileClasspath");

        // then
        assertOutputContains(debug, "com.google.code.findbugs:jsr305:3.0.2");
        assertOutputDoesNotContain(debug, "org.slf4j:slf4j-api"); // the dependency of the release build type

        // when
        var release = succeeds(":lib:dependencies", "--configuration", "releaseCompileClasspath");

        // then
        assertOutputContains(release, "org.slf4j:slf4j-api:2.0.13");
        assertOutputDoesNotContain(release, "com.google.code.findbugs:jsr305"); // the dependency of the debug build type
    }

    @Test
    void lintChecks_configuration_routes_lint_rule_jars() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              dependencies {
                lintChecks ["com.slack.lint:slack-lint-checks:0.7.4"]
              }
            }
            """);

        // when
        var result = succeeds(":lib:dependencies", "--configuration", "lintChecks");

        // then
        assertOutputContains(result, "com.slack.lint:slack-lint-checks:0.7.4");
    }
}
