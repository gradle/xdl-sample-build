package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * The {@code run} task of a Kotlin JVM application, with the main class and the JVM arguments that
 * {@code HasJvmApplicationReaction} in {@code :common} sets.
 */
class KotlinJvmApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void run_executes_main_class_with_jvm_arguments() {
        // given
        writeDefaultSettings("app");
        file("app/build.gradle.xdl", """
            kotlinJvmApplication {
              mainClass "org.example.app.AppKt"
              jvmArguments ["-Dapp.greeting=bonjour"]
            }
            """);
        file("app/src/main/kotlin/org/example/app/App.kt", """
            package org.example.app

            fun main() {
                println("greeting is " + System.getProperty("app.greeting"))
            }
            """);

        // when
        var result = succeeds(":app:run");

        // then
        assertOutputContains(result, "greeting is bonjour");
    }
}
