package local.kmp

import local.common.AbstractEcosystemTest

/**
 * The {@code run} task of a Kotlin JVM application, with the main class and the JVM arguments that
 * {@code HasJvmApplicationReaction} in {@code :common} sets.
 */
class KotlinJvmApplicationIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "run executes main class with jvm arguments"() {
        given:
        writeDefaultSettings(["app"])
        file("app/build.gradle.xdl", '''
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
