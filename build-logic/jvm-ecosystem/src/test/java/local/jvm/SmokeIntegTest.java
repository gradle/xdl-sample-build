package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The build of a {@code javaLibrary} from end to end. It checks the resolution of the plugin from the test
 * repository, the evaluation of the {@code .gradle.xdl} scripts and the run of {@link JavaLibraryReaction}.
 */
class SmokeIntegTest extends AbstractEcosystemTest {

    @Test
    void java_library_compiles() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {}
            """);
        file("lib/src/main/java/org/example/Thing.java", """
            package org.example;

            public class Thing {}
            """);

        // when
        var result = succeeds(":lib:build");

        // then
        assertTaskOutcome(result, ":lib:compileJava", SUCCESS);
    }
}
