package local.jvm

import local.common.AbstractEcosystemTest

/** The {@code run} task of a {@code jvmApplication}, with its main class in {@code src/common/java}. */
class JvmApplicationIntegTest extends AbstractEcosystemTest {

    def "run executes the common main class"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
            jvmApplication {
              mainClass "org.example.app.App"
              targets [
                17: {},
                21: {}
              ]
            }
            ''')
        file("app/src/common/java/org/example/app/App.java", '''
            package org.example.app;

            public class App {
                public static void main(String[] args) {
                    System.out.println("common main running");
                }
            }
            ''')

        when:
        def result = succeeds(":app:run")

        then:
        result.output.contains("common main running")
    }
}
