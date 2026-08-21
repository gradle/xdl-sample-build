package org.gradle.experimental.common

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

/**
 * Base fixture for TestKit specs. Scaffolds an xdcl consumer build that resolves
 * the plugin under test as an included build, and runs it with the xdcl-enabled
 * distribution executing this test.
 */
abstract class AbstractEcosystemTest extends Specification {

    @TempDir
    Path projectDir

    /** The plugin ids the scaffolded settings applies. Override per ecosystem. */
    protected List<String> pluginIds() {
        ['org.gradle.experimental.jvm-ecosystem']
    }

    /**
     * Repository notations (xdcl syntax) for dependencyResolutionManagement.
     * Override per ecosystem (e.g. android adds Google's maven as a URL string —
     * the settings schema has no :google symbol).
     */
    protected List<String> repositoryNotations() {
        [':mavenCentral']
    }

    /**
     * Repository notations for pluginManagement, resolving the included build's
     * own dependencies (e.g. AGP from Google's maven). Empty (the default) writes
     * nothing, keeping Gradle's plugin-portal default.
     */
    protected List<String> pluginRepositoryNotations() {
        []
    }

    /**
     * Writes settings.gradle.xdcl applying the plugin(s). Since javaVersion is strictly
     * required, a settings-stratum default supplies it build-wide.
     */
    void writeSettings(List<String> includes, String defaults = null) {
        def sb = new StringBuilder()
        sb << 'settings {\n'
        sb << '  pluginManagement {\n'
        sb << "    includedBuilds [\"${pluginBuildDir()}\"]\n"
        if (!pluginRepositoryNotations().empty) {
            sb << "    repositories [${pluginRepositoryNotations().join(', ')}]\n"
        }
        sb << '  }\n'
        sb << "  plugins [${pluginIds().collect { "{ id \"$it\" }" }.join(', ')}]\n"
        sb << '  dependencyResolutionManagement {\n'
        sb << "    repositories [${repositoryNotations().join(', ')}]\n"
        sb << '  }\n'
        sb << '  rootProject { name "example" }\n'
        if (!includes.empty) {
            sb << "  include [${includes.collect { "\"$it\"" }.join(', ')}]\n"
        }
        if (defaults != null) {
            sb << defaults << '\n'
        }
        sb << '}\n'
        file('settings.gradle.xdcl', sb.toString())
    }

    /** The default settings: javaVersion 17 supplied via settings defaults. */
    void writeDefaultSettings(List<String> includes) {
        writeSettings(includes, '  defaults [\n    HasJavaTarget { javaVersion 17 }\n  ]')
    }

    File file(String relativePath, String content) {
        Path target = projectDir.resolve(relativePath)
        Files.createDirectories(target.parent)
        Files.writeString(target, content)
        return target.toFile()
    }

    BuildResult succeeds(String... arguments) {
        runner(arguments).build()
    }

    BuildResult fails(String... arguments) {
        runner(arguments).buildAndFail()
    }

    private GradleRunner runner(String... arguments) {
        GradleRunner.create()
                .withGradleInstallation(new File(System.getProperty('xdcl.gradle.home')))
                .withProjectDir(projectDir.toFile())
                .withArguments(arguments)
                .forwardOutput()
    }

    private static String pluginBuildDir() {
        System.getProperty('xdcl.plugin.build.dir')
    }
}
