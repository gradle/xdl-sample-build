package local.kmp;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * The group and the version that the trait reaction of {@code HasGroupAndVersion} sets on a Kotlin project
 * ({@code HasGroupAndVersionReaction} in {@code :common}).
 */
class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        return List.of("local.kmp-ecosystem");
    }

    @Test
    void group_and_version_reach_the_project_for_kotlin_roots() {
        // given
        writeDefaultSettings("jvm-lib", "kmp-lib");
        file("jvm-lib/build.gradle.xdl", """
            kotlinJvmLibrary {
              group "org.example.jvm"
              version "1.2.3"
            }
            """);
        file("kmp-lib/build.gradle.xdl", """
            kotlinLibrary {
              group "org.example.kmp"
              version "4.5.6"
              targets {
                jvm {}
              }
            }
            """);

        // when
        var jvmLib = succeeds(":jvm-lib:properties");

        // then
        assertOutputContains(jvmLib, "group: org.example.jvm");
        assertOutputContains(jvmLib, "version: 1.2.3");

        // when
        var kmpLib = succeeds(":kmp-lib:properties");

        // then
        assertOutputContains(kmpLib, "group: org.example.kmp");
        assertOutputContains(kmpLib, "version: 4.5.6");
    }
}
