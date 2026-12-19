package local.android

/**
 * The configurations of the dependencies that an {@code androidLibrary} block declares for a build type and for lint
 * rules. See {@code AndroidSupport}.
 */
class AndroidBuildTypesIntegTest extends AbstractAndroidEcosystemTest {

    def "debug and release receive their own dependencies"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
            ''')

        when:
        def debug = succeeds(":lib:dependencies", "--configuration", "debugCompileClasspath")

        then:
        debug.output.contains("com.google.code.findbugs:jsr305:3.0.2")
        !debug.output.contains("org.slf4j:slf4j-api") // the dependency of the release build type

        when:
        def release = succeeds(":lib:dependencies", "--configuration", "releaseCompileClasspath")

        then:
        release.output.contains("org.slf4j:slf4j-api:2.0.13")
        !release.output.contains("com.google.code.findbugs:jsr305") // the dependency of the debug build type
    }

    def "lintChecks configuration routes lint rule jars"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              dependencies {
                lintChecks ["com.slack.lint:slack-lint-checks:0.7.4"]
              }
            }
            ''')

        when:
        def result = succeeds(":lib:dependencies", "--configuration", "lintChecks")

        then:
        result.output.contains("com.slack.lint:slack-lint-checks:0.7.4")
    }
}
