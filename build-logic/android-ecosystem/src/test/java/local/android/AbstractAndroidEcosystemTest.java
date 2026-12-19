package local.android;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.BeforeEach;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * The fixture of the integration tests of the {@code local.android-ecosystem} plugin. Its test builds apply the
 * plugin, resolve from Google's Maven repository, and find the Android SDK of the machine through
 * {@code local.properties}.
 */
abstract class AbstractAndroidEcosystemTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.android-ecosystem");
    }

    @Override
    protected List<String> repositoryNotations() {
        return List.of(":mavenCentral", "\"https://dl.google.com/dl/android/maven2/\"");
    }

    @Override
    protected List<String> pluginRepositoryNotations() {
        // The plugin under test depends on the Android Gradle Plugin, which the test builds resolve from Google's Maven
        // repository. The Gradle Plugin Portal does not proxy that repository.
        return List.of(":gradlePluginPortal", ":mavenCentral", "\"https://dl.google.com/dl/android/maven2/\"");
    }

    @BeforeEach
    void writeAndroidProperties() {
        String androidHome = System.getenv("ANDROID_HOME");
        String sdkDir = androidHome != null && !androidHome.isEmpty()
            ? androidHome
            : System.getProperty("user.home") + "/Library/Android/sdk";
        file("local.properties", "sdk.dir=" + sdkDir + "\n");
        // Builds that run the Android Gradle Plugin, R8 and Compose exceed 512 MiB, the default heap of the TestKit
        // daemon.
        file("gradle.properties", "org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g\n");
    }

    void writeAndroidDefaultSettings(String... includes) {
        writeSettings(List.of(includes), "  defaults [\n    AndroidSoftware { jdkVersion 17 }\n  ]");
    }

    /**
     * A class file of the simple name {@code className} under the build directory of the project {@code projectName}.
     *
     * @throws AssertionError when the build directory holds no such class file.
     */
    File findClassFile(String projectName, String className) {
        Path buildDir = projectDir.resolve(projectName + "/build");
        try (Stream<Path> files = Files.walk(buildDir)) {
            return files
                .filter(file -> file.getFileName().toString().equals(className + ".class"))
                .findFirst()
                .map(Path::toFile)
                .orElseThrow(() -> new AssertionError("no " + className + ".class under " + buildDir));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
