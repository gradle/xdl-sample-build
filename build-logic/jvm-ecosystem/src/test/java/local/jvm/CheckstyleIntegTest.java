package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;

/**
 * The Checkstyle checks of a {@code javaLibrary} whose {@code checkstyle} block sets no property
 * ({@link CheckstyleReaction}).
 */
class CheckstyleIntegTest extends AbstractEcosystemTest {

    @BeforeEach
    void setup() {
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              checkstyle {}
            }
            """);
        file("config/checkstyle.xml", """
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
            """);
        file("config/suppressions.xml", """
            <!DOCTYPE suppressions PUBLIC
                "-//Puppy Crawl//DTD Suppressions 1.1//EN"
                "http://www.puppycrawl.com/dtds/suppressions_1_1.dtd">

            <suppressions>
                <suppress checks="TypeName"
                      files="bad_name.java"/>
            </suppressions>
            """);
    }

    @Test
    void violation_fails_checkstyleMain() {
        // given
        file("lib/src/main/java/org/example/example.java", """
            package org.example;

            // This should cause a checkstyle failure
            public class example { }
            """);

        // when
        var result = fails(":lib:checkstyleMain");

        // then
        assertOutputContains(result, "Execution failed for task ':lib:checkstyleMain'");
        assertOutputContains(result, "Checkstyle rule violations were found");
    }

    @Test
    void suppressions_file_is_honored() {
        // given
        file("lib/src/main/java/org/example/bad_name.java", """
            package org.example;

            // This should be suppressed by the checkstyle configuration
            public class bad_name { }
            """);

        // when
        var result = succeeds(":lib:checkstyleMain");

        // then
        assertTaskOutcome(result, ":lib:checkstyleMain", SUCCESS);
    }

    @Test
    void checkstyle_is_part_of_the_check_lifecycle() {
        // given
        file("lib/src/main/java/org/example/NoViolations.java", """
            package org.example;

            public class NoViolations { }
            """);

        // when
        var result = succeeds(":lib:check");

        // then
        assertTaskOutcome(result, ":lib:checkstyleMain", SUCCESS);
    }
}
