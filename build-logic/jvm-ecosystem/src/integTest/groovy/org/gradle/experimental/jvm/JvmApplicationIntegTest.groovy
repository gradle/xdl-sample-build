package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

class JvmApplicationIntegTest extends AbstractEcosystemTest {

    def "run executes the common main class"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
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
