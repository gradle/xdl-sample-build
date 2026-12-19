package local.jvm

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The Checkstyle checks of a {@code javaLibrary} whose {@code checkstyle} block sets no property
 * ({@link CheckstyleReaction}).
 */
class CheckstyleIntegTest extends AbstractEcosystemTest {

    def setup() {
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            javaLibrary {
              checkstyle {}
            }
            ''')
        file("config/checkstyle.xml", '''
            <!DOCTYPE module PUBLIC
                    "-//Puppy Crawl//DTD Check Configuration 1.2//EN"
                    "http://www.puppycrawl.com/dtds/configuration_1_2.dtd">
            <module name="Checker">
                <module name="SuppressionFilter">
                    <property name="file" value="${config_loc}/suppressions.xml"/>
                </module>
                <module name="TreeWalker">
                    <module name="TypeName"/>
                </module>
            </module>
            ''')
        file("config/suppressions.xml", '''
            <!DOCTYPE suppressions PUBLIC
                "-//Puppy Crawl//DTD Suppressions 1.1//EN"
                "http://www.puppycrawl.com/dtds/suppressions_1_1.dtd">

            <suppressions>
                <suppress checks="TypeName"
                      files="bad_name.java"/>
            </suppressions>
            ''')
    }

    def "violation fails checkstyleMain"() {
        given:
        file("lib/src/main/java/org/example/example.java", '''
            package org.example;

            // This should cause a checkstyle failure
            public class example { }
            ''')

        when:
        def result = fails(":lib:checkstyleMain")

        then:
        result.output.contains("Execution failed for task ':lib:checkstyleMain'")
        result.output.contains("Checkstyle rule violations were found")
    }

    def "suppressions file is honored"() {
        given:
        file("lib/src/main/java/org/example/bad_name.java", '''
            package org.example;

            // This should be suppressed by the checkstyle configuration
            public class bad_name { }
            ''')

        when:
        def result = succeeds(":lib:checkstyleMain")

        then:
        result.task(":lib:checkstyleMain").outcome == SUCCESS
    }

    def "checkstyle is part of the check lifecycle"() {
        given:
        file("lib/src/main/java/org/example/NoViolations.java", '''
            package org.example;

            public class NoViolations { }
            ''')

        when:
        def result = succeeds(":lib:check")

        then:
        result.task(":lib:checkstyleMain").outcome == SUCCESS
    }
}
