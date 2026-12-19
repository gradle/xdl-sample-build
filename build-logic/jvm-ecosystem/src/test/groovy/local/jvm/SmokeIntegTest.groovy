package local.jvm

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The build of a {@code javaLibrary} from end to end. It checks the resolution of the plugin from the included
 * plugin build, the evaluation of the {@code .gradle.xdl} scripts and the run of {@link JavaLibraryReaction}.
 */
class SmokeIntegTest extends AbstractEcosystemTest {

    def "java library compiles"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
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
