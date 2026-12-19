package local.common;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.BuildTask;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The base class of the integration tests of the ecosystem plugins. A test writes a build configured in XDL, the test
 * build, into {@code projectDir}. The test build resolves the plugins under test from the Maven repositories in the
 * directories that the system property {@code xdl.plugin.repo.dirs} names, separated by the path separator, in the
 * version that the system property {@code xdl.plugin.version} names. TestKit runs it with the Gradle installation that
 * the system property {@code xdl.gradle.home} names. The name of a test method is a sentence, with underscores in place
 * of spaces, which its display name restores.
 */
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public abstract class AbstractEcosystemTest {

    @TempDir
    protected Path projectDir;

    /**
     * Whether the test build runs with isolated projects, which also turn on the configuration cache. A test sets it
     * to false when the test build applies a plugin that does not support isolated projects.
     */
    protected boolean isolatedProjects = true;

    /** The ids of the plugins that the settings file of the test build applies. */
    protected List<String> pluginIds() {
        return List.of("local.jvm-ecosystem");
    }

    /**
     * The repositories of {@code dependencyResolutionManagement} in the test build. Each is a
     * {@code RepositoryNotation} of the Gradle bootstrap schema, written in the configuration language, such as
     * {@code :mavenCentral} or a URL in quotes.
     */
    protected List<String> repositoryNotations() {
        return List.of(":mavenCentral");
    }

    /**
     * The repositories of {@code pluginManagement} in the test build, in the form of {@link #repositoryNotations},
     * after the repositories of the plugins under test. Gradle resolves the external dependencies of the plugins under
     * test from them. The default is the Gradle Plugin Portal.
     */
    protected List<String> pluginRepositoryNotations() {
        return List.of(":gradlePluginPortal");
    }

    /**
     * Writes the settings file of the test build, which includes the projects {@code includes}. {@code defaults} is
     * the text of a {@code defaults} list, or null for none. This method writes it as is into the {@code settings}
     * block.
     */
    protected void writeSettings(List<String> includes, String defaults) {
        String version = pluginVersion();
        var settings = new StringBuilder("""
            settings {
              pluginManagement {
                repositories [%s]
              }
              plugins [%s]
              dependencyResolutionManagement {
                repositories [%s]
              }
              rootProject { name "example" }
            """.formatted(
            joined(Stream.concat(pluginUnderTestRepositoryNotations(), pluginRepositoryNotations().stream())),
            joined(pluginIds().stream().map(id -> "{ id \"%s\" version \"%s\" }".formatted(id, version))),
            joined(repositoryNotations().stream())
        ));
        if (!includes.isEmpty()) {
            settings.append("  include [").append(joined(includes.stream().map(path -> "\"" + path + "\""))).append("]\n");
        }
        if (defaults != null) {
            settings.append(defaults).append('\n');
        }
        settings.append("}\n");
        file("settings.gradle.xdl", settings.toString());
    }

    /** Writes the settings file of the test build, which includes the projects {@code includes}, with no defaults. */
    protected void writeSettings(String... includes) {
        writeSettings(List.of(includes), null);
    }

    /**
     * Writes the settings file of the test build with a defaults rule that sets {@code javaVersion} to 17 for every
     * {@code HasJavaTarget}. {@code HasJavaTarget} requires {@code javaVersion}, with no default.
     */
    protected void writeDefaultSettings(String... includes) {
        writeSettings(List.of(includes), "  defaults [\n    HasJavaTarget { javaVersion 17 }\n  ]");
    }

    protected File file(String relativePath, String content) {
        Path target = projectDir.resolve(relativePath);
        try {
            Files.createDirectories(target.getParent());
            Files.writeString(target, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return target.toFile();
    }

    /** The files directly in the directory {@code relativePath} of the test build, none when it does not exist. */
    protected List<File> filesIn(String relativePath) {
        File[] files = projectDir.resolve(relativePath).toFile().listFiles();
        return files == null ? List.of() : List.of(files);
    }

    protected BuildResult succeeds(String... arguments) {
        return runner(arguments).build();
    }

    protected BuildResult fails(String... arguments) {
        return runner(arguments).buildAndFail();
    }

    /** Asserts that the build ran the task {@code taskPath}, with the outcome {@code expected}. */
    protected static void assertTaskOutcome(BuildResult result, String taskPath, TaskOutcome expected) {
        BuildTask task = result.task(taskPath);
        assertNotNull(task, () -> "the build did not run " + taskPath + ". It ran " + result.getTasks().stream()
            .map(ran -> ran.getPath() + " " + ran.getOutcome())
            .collect(Collectors.joining(", ")));
        assertEquals(expected, task.getOutcome(), () -> "the outcome of " + taskPath);
    }

    /** Asserts that the build did not run the task {@code taskPath}. */
    protected static void assertTaskNotRun(BuildResult result, String taskPath) {
        assertNull(result.task(taskPath), () -> "the build ran " + taskPath);
    }

    /** Asserts that the output of the build, which the test log holds, contains {@code expected}. */
    protected static void assertOutputContains(BuildResult result, String expected) {
        assertTrue(result.getOutput().contains(expected), () -> "the output of the build does not contain '" + expected + "'");
    }

    /** Asserts that the output of the build, which the test log holds, does not contain {@code unexpected}. */
    protected static void assertOutputDoesNotContain(BuildResult result, String unexpected) {
        assertFalse(result.getOutput().contains(unexpected), () -> "the output of the build contains '" + unexpected + "'");
    }

    /** The major version of the class file {@code classFile}, such as 61 for Java 17. */
    protected static int classFileMajorVersion(File classFile) {
        try {
            byte[] bytes = Files.readAllBytes(classFile.toPath());
            return ((bytes[6] & 0xff) << 8) | (bytes[7] & 0xff);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The init script of every test build. Gradle deletes the caches of an older Gradle version from the TestKit
     * Gradle user home one day after their last use, instead of 7 days for a snapshot and 30 for a release. Gradle
     * never deletes the caches of the version that runs, nor of a newer one.
     */
    private static final File CACHE_RETENTION_INIT_SCRIPT = writeCacheRetentionInitScript();

    private static File writeCacheRetentionInitScript() {
        try {
            File script = File.createTempFile("cache-retention", ".init.gradle");
            script.deleteOnExit();
            Files.writeString(script.toPath(), """
                beforeSettings { settings ->
                    settings.caches {
                        snapshotWrappers.removeUnusedEntriesAfterDays = 1
                        releasedWrappers.removeUnusedEntriesAfterDays = 1
                    }
                }
                """);
            return script;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private GradleRunner runner(String... arguments) {
        var allArguments = new ArrayList<String>();
        allArguments.add("-Dorg.gradle.isolated-projects=" + isolatedProjects);
        allArguments.addAll(List.of("--init-script", CACHE_RETENTION_INIT_SCRIPT.getAbsolutePath()));
        allArguments.addAll(javaInstallationArguments());
        allArguments.addAll(List.of(arguments));
        return GradleRunner.create()
            .withGradleInstallation(new File(System.getProperty("xdl.gradle.home")))
            .withProjectDir(projectDir.toFile())
            .withArguments(allArguments)
            .forwardOutput();
    }

    /**
     * The Java installations of the test build: the ones that the system property {@code xdl.test.java.installations}
     * names, separated by commas, and the JVM that runs it. The test build neither detects nor downloads any other.
     */
    private static List<String> javaInstallationArguments() {
        var installationArguments = new ArrayList<String>();
        installationArguments.add("-Dorg.gradle.java.installations.auto-detect=false");
        installationArguments.add("-Dorg.gradle.java.installations.auto-download=false");
        String installations = System.getProperty("xdl.test.java.installations", "");
        if (!installations.isEmpty()) {
            installationArguments.add("-Dorg.gradle.java.installations.paths=" + installations);
        }
        return installationArguments;
    }

    /** The Maven repositories of the plugins under test, each as a URL in quotes. */
    private static Stream<String> pluginUnderTestRepositoryNotations() {
        return Arrays.stream(System.getProperty("xdl.plugin.repo.dirs").split(File.pathSeparator))
            .map(dir -> "\"" + new File(dir).toURI() + "\"");
    }

    private static String pluginVersion() {
        return System.getProperty("xdl.plugin.version");
    }

    private static String joined(Stream<String> elements) {
        return elements.collect(Collectors.joining(", "));
    }
}
