package local.android

import local.common.AbstractEcosystemTest

/**
 * The fixture of the integration tests of the {@code local.android-ecosystem} plugin. Its test builds apply the
 * plugin, resolve from Google's Maven repository, and find the Android SDK of the machine through
 * {@code local.properties}.
 */
abstract class AbstractAndroidEcosystemTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.android-ecosystem']
    }

    @Override
    protected List<String> repositoryNotations() {
        [':mavenCentral', '"https://dl.google.com/dl/android/maven2/"']
    }

    @Override
    protected List<String> pluginRepositoryNotations() {
        // The plugin under test depends on the Android Gradle Plugin, which the test builds resolve from Google's Maven
        // repository. The Gradle Plugin Portal does not proxy that repository.
        [':gradlePluginPortal', ':mavenCentral', '"https://dl.google.com/dl/android/maven2/"']
    }

    def setup() {
        def sdkDir = System.getenv('ANDROID_HOME') ?: "${System.getProperty('user.home')}/Library/Android/sdk"
        file('local.properties', "sdk.dir=${sdkDir}\n")
        // Builds that run the Android Gradle Plugin, R8 and Compose exceed 512 MiB, the default heap of the TestKit
        // daemon.
        file('gradle.properties', 'org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g\n')
    }

    void writeAndroidDefaultSettings(List<String> includes) {
        writeSettings(includes, '  defaults [\n    AndroidSoftware { jdkVersion 17 }\n  ]')
    }

    /** The major version of the class file {@code classFile}, such as 61 for Java 17. */
    static int classFileMajorVersion(File classFile) {
        def bytes = classFile.bytes
        (bytes[6] << 8) | (bytes[7] & 0xff)
    }

    /**
     * A class file of the simple name {@code className} under the build directory of the project {@code projectName}.
     *
     * @throws AssertionError when the build directory holds no such class file.
     */
    File findClassFile(String projectName, String className) {
        def buildDir = projectDir.resolve("${projectName}/build")
        def found = null
        buildDir.toFile().eachFileRecurse { f ->
            if (found == null && f.name == "${className}.class") {
                found = f
            }
        }
        assert found != null: "no ${className}.class under ${buildDir}"
        found
    }
}
