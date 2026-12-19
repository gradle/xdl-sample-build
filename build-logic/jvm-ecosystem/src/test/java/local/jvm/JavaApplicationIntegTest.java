package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

/**
 * The {@code run} task of a {@code javaApplication}, with the main class and the JVM arguments of its block
 * ({@link local.common.HasJvmApplicationReaction}).
 */
class JavaApplicationIntegTest extends AbstractEcosystemTest {

    @Test
    void run_executes_main_class_with_jvm_arguments() {
        // given
        writeDefaultSettings("app");
        file("app/build.gradle.xdl", """
            javaApplication {
              mainClass "org.example.app.App"
              jvmArguments ["-Dgreeting.name=xdl"]
            }
            """);
        file("app/src/main/java/org/example/app/App.java", """
            package org.example.app;

            public class App {
                public static void main(String[] args) {
                    System.out.println("Hello, " + System.getProperty("greeting.name") + "!");
                }
            }
            """);

        // when
        var result = succeeds(":app:run");

        // then
        assertOutputContains(result, "Hello, xdl!");
    }
}
