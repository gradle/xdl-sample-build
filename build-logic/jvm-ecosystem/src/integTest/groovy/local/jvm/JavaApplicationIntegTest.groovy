package local.jvm

import local.common.AbstractEcosystemTest

/**
 * The {@code run} task of a {@code javaApplication}, with the main class and the JVM arguments of its block
 * ({@link local.common.HasJvmApplicationReaction}).
 */
class JavaApplicationIntegTest extends AbstractEcosystemTest {

    def "run executes main class with jvm arguments"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            javaApplication {
              mainClass "org.example.app.App"
              jvmArguments ["-Dgreeting.name=xdl"]
            }
            ''')
        file("app/src/main/java/org/example/app/App.java", '''
            package org.example.app;

            public class App {
                public static void main(String[] args) {
                    System.out.println("Hello, " + System.getProperty("greeting.name") + "!");
                }
            }
            ''')

        when:
        def result = succeeds(":app:run")

        then:
        result.output.contains("Hello, xdl!")
    }
}
