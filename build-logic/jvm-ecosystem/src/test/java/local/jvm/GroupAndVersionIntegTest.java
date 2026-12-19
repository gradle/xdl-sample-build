package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

/**
 * The group and the version of a project, which its {@code javaLibrary} block sets
 * ({@link local.common.HasGroupAndVersionReaction}).
 */
class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    @Test
    void group_and_version_reach_the_project_for_jvm_roots() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              group "org.example.identity"
              version "1.2.3"
            }
            """);

        // when
        var result = succeeds(":lib:properties");

        // then
        assertOutputContains(result, "group: org.example.identity");
        assertOutputContains(result, "version: 1.2.3");
    }
}
