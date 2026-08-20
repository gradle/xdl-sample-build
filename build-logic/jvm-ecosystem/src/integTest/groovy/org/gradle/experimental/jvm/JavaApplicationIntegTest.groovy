package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

class JavaApplicationIntegTest extends AbstractEcosystemTest {

    def "run executes main class with jvm arguments"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            javaApplication {
              mainClass "org.example.app.App"
              jvmArguments ["-Dgreeting.name=xdcl"]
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
        result.output.contains("Hello, xdcl!")
    }
}
