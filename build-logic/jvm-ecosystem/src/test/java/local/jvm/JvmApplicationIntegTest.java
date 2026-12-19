package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

/** The {@code run} task of a {@code jvmApplication}, with its main class in {@code src/common/java}. */
class JvmApplicationIntegTest extends AbstractEcosystemTest {

    @Test
    void run_executes_the_common_main_class() {
        // given
        writeDefaultSettings("app");
        file("app/build.gradle.xdl", """
            jvmApplication {
              mainClass "org.example.app.App"
              targets [
                17: {},
                21: {}
              ]
            }
            """);
        file("app/src/common/java/org/example/app/App.java", """
            package org.example.app;

            public class App {
                public static void main(String[] args) {
                    System.out.println("common main running");
                }
            }
            """);

        // when
        var result = succeeds(":app:run");

        // then
        assertOutputContains(result, "common main running");
    }
}
