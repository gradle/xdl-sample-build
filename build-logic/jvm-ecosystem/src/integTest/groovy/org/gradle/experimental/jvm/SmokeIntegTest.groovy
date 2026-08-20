package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Proves the end-to-end wiring: the plugin resolves as an included build, the xdcl
 * distribution evaluates the scripts, and the javaLibrary reaction fires.
 */
class SmokeIntegTest extends AbstractEcosystemTest {

    def "java library compiles"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            javaLibrary {}
            ''')
        file("lib/src/main/java/org/example/Thing.java", '''
            package org.example;

            public class Thing {}
            ''')

        when:
        def result = succeeds(":lib:build")

        then:
        result.task(":lib:compileJava").outcome == SUCCESS
    }
}
