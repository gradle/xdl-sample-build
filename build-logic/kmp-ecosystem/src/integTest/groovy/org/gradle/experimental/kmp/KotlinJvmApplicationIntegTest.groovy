package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

class KotlinJvmApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "run executes main class with jvm arguments"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdcl", '''
            kotlinJvmApplication {
              mainClass "org.example.app.AppKt"
              jvmArguments ["-Dapp.greeting=bonjour"]
            }
            ''')
        file("app/src/main/kotlin/org/example/app/App.kt", '''
            package org.example.app

            fun main() {
                println("greeting is " + System.getProperty("app.greeting"))
            }
            ''')

        when:
        def result = succeeds(":app:run")

        then:
        result.output.contains("greeting is bonjour")
    }
}
