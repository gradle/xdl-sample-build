package local.common

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

/**
 * The base class of the integration tests of the ecosystem plugins. A test writes a build configured in XDL, the test
 * build, into {@code projectDir}. The test build resolves the plugins under test from the Maven repositories in the
 * directories that the system property {@code xdl.plugin.repo.dirs} names, separated by the path separator, in the
 * version that the system property {@code xdl.plugin.version} names. TestKit runs it with the Gradle installation that
 * the system property {@code xdl.gradle.home} names.
 */
abstract class AbstractEcosystemTest extends Specification {

    @TempDir
    Path projectDir

    /**
     * Whether the test build runs with isolated projects, which also turn on the configuration cache. A test sets it
     * to false when the test build applies a plugin that does not support isolated projects.
     */
    boolean isolatedProjects = true

    /** The ids of the plugins that the settings file of the test build applies. */
    protected List<String> pluginIds() {
        ['local.jvm-ecosystem']
    }

    /**
     * The repositories of {@code dependencyResolutionManagement} in the test build. Each is a
     * {@code RepositoryNotation} of the Gradle bootstrap schema, written in the configuration language, such as
     * {@code :mavenCentral} or a URL in quotes.
     */
    protected List<String> repositoryNotations() {
        [':mavenCentral']
    }

    /**
     * The repositories of {@code pluginManagement} in the test build, in the form of {@link #repositoryNotations},
     * after the repositories of the plugins under test. Gradle resolves the external dependencies of the plugins under
     * test from them. The default is the Gradle Plugin Portal.
     */
    protected List<String> pluginRepositoryNotations() {
        [':gradlePluginPortal']
    }

    /**
     * Writes the settings file of the test build, which includes the projects {@code includes}. {@code defaults} is
     * the text of a {@code defaults} list, or null for none. This method writes it as is into the {@code settings}
     * block.
     */
    void writeSettings(List<String> includes, String defaults = null) {
        def sb = new StringBuilder()
        sb << 'settings {\n'
        sb << '  pluginManagement {\n'
        sb << "    repositories [${(pluginUnderTestRepositoryNotations() + pluginRepositoryNotations()).join(', ')}]\n"
        sb << '  }\n'
        def version = pluginVersion()
        sb << "  plugins [${pluginIds().collect { "{ id \"$it\" version \"$version\" }" }.join(', ')}]\n"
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
        file('settings.gradle.xdl', sb.toString())
    }

    /**
     * Writes the settings file of the test build with a defaults rule that sets {@code javaVersion} to 17 for every
     * {@code HasJavaTarget}. {@code HasJavaTarget} requires {@code javaVersion}, with no default.
     */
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

    /**
     * The init script of every test build. Gradle deletes the caches of an older Gradle version from the TestKit
     * Gradle user home one day after their last use, instead of 7 days for a snapshot and 30 for a release. Gradle
     * never deletes the caches of the version that runs, nor of a newer one.
     */
    private static final File CACHE_RETENTION_INIT_SCRIPT = writeCacheRetentionInitScript()

    private static File writeCacheRetentionInitScript() {
        File script = File.createTempFile('cache-retention', '.init.gradle')
        script.deleteOnExit()
        script.text = '''\
            beforeSettings { settings ->
                settings.caches {
                    snapshotWrappers.removeUnusedEntriesAfterDays = 1
                    releasedWrappers.removeUnusedEntriesAfterDays = 1
                }
            }
            '''.stripIndent()
        script
    }

    private GradleRunner runner(String... arguments) {
        GradleRunner.create()
                .withGradleInstallation(new File(System.getProperty('xdl.gradle.home')))
                .withProjectDir(projectDir.toFile())
                .withArguments(['-Dorg.gradle.isolated-projects=' + isolatedProjects,
                                '--init-script', CACHE_RETENTION_INIT_SCRIPT.absolutePath] + arguments.toList())
                .forwardOutput()
    }

    /** The Maven repositories of the plugins under test, each as a URL in quotes. */
    private static List<String> pluginUnderTestRepositoryNotations() {
        System.getProperty('xdl.plugin.repo.dirs').split(File.pathSeparator).collect { "\"${new File(it).toURI()}\"" }
    }

    private static String pluginVersion() {
        System.getProperty('xdl.plugin.version')
    }
}
