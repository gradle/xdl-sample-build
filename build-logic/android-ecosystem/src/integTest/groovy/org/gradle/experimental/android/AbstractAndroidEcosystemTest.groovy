package org.gradle.experimental.android

import org.gradle.experimental.common.AbstractEcosystemTest

/**
 * Base for android specs: applies the android-ecosystem plugin, adds Google's
 * maven repository, and points AGP at the machine SDK via local.properties.
 */
abstract class AbstractAndroidEcosystemTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.android-ecosystem']
    }

    @Override
    protected List<String> repositoryNotations() {
        [':mavenCentral', '"https://dl.google.com/dl/android/maven2/"']
    }

    @Override
    protected List<String> pluginRepositoryNotations() {
        // AGP (a dependency of the included plugin build) resolves from Google's
        // maven, which the plugin-portal default does not proxy.
        [':gradlePluginPortal', ':mavenCentral', '"https://dl.google.com/dl/android/maven2/"']
    }

    def setup() {
        def sdkDir = System.getenv('ANDROID_HOME') ?: "${System.getProperty('user.home')}/Library/Android/sdk"
        file('local.properties', "sdk.dir=${sdkDir}\n")
        // AGP + R8 + compose overwhelm the 512 MiB TestKit-daemon default heap.
        file('gradle.properties', 'org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g\n')
    }

    /** The default settings: jdkVersion 17 supplied via settings defaults. */
    void writeAndroidDefaultSettings(List<String> includes) {
        writeSettings(includes, '  defaults [\n    AndroidSoftware { jdkVersion 17 }\n  ]')
    }

    /** The major version of a compiled class file (61 = Java 17). */
    static int classFileMajorVersion(File classFile) {
        def bytes = classFile.bytes
        (bytes[6] << 8) | (bytes[7] & 0xff)
    }

    /** Finds a compiled class by simple name under a project's build directory. */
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
