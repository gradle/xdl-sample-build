package local.jvm

import local.common.AbstractEcosystemTest

/**
 * The group and the version of a project, which its {@code javaLibrary} block sets
 * ({@link local.common.HasGroupAndVersionReaction}).
 */
class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    def "group and version reach the project for jvm roots"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            javaLibrary {
              group "org.example.identity"
              version "1.2.3"
            }
            ''')

        when:
        def result = succeeds(":lib:properties")

        then:
        result.output.contains("group: org.example.identity")
        result.output.contains("version: 1.2.3")
    }
}
