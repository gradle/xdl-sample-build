package local.buildlogic;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Nested;
import org.gradle.jvm.toolchain.JavaLauncher;
import org.gradle.process.CommandLineArgumentProvider;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Gives the installations of the Java toolchains of the test builds to the tests, in the system property
 * {@code xdl.test.java.installations}, separated by commas. The toolchains are inputs of the test task, so Gradle
 * resolves them, and downloads a missing one, before the tests run.
 */
public abstract class TestJavaInstallationsArguments implements CommandLineArgumentProvider {

    @Nested
    public abstract ListProperty<JavaLauncher> getLaunchers();

    @Override
    public Iterable<String> asArguments() {
        String installations = getLaunchers().get().stream()
            .map(launcher -> launcher.getMetadata().getInstallationPath().getAsFile().getAbsolutePath())
            .collect(Collectors.joining(","));
        return List.of("-Dxdl.test.java.installations=" + installations);
    }
}
