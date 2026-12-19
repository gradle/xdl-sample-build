package local.android;

import org.junit.jupiter.api.Test;

/**
 * The group and the version that the {@code HasGroupAndVersion} trait gives an Android project. See
 * {@code HasGroupAndVersionReaction} in {@code :common}.
 */
class AndroidGroupAndVersionIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void group_and_version_reach_the_project_for_android_roots() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              group "org.example.android"
              version "3.1.4"
            }
            """);

        // when
        var result = succeeds(":lib:properties");

        // then
        assertOutputContains(result, "group: org.example.android");
        assertOutputContains(result, "version: 3.1.4");
    }
}
