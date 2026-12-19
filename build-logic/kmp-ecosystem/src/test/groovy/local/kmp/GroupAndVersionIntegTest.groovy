package local.kmp

import local.common.AbstractEcosystemTest

/**
 * The group and the version that the trait reaction of {@code HasGroupAndVersion} sets on a Kotlin project
 * ({@code HasGroupAndVersionReaction} in {@code :common}).
 */
class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.kmp-ecosystem']
    }

    def "group and version reach the project for kotlin roots"() {
        given:
        writeDefaultSettings(["jvm-lib", "kmp-lib"])
        file("jvm-lib/build.gradle.xdl", '''
            kotlinJvmLibrary {
              group "org.example.jvm"
              version "1.2.3"
            }
            ''')
        file("kmp-lib/build.gradle.xdl", '''
            kotlinLibrary {
              group "org.example.kmp"
              version "4.5.6"
              targets {
                jvm {}
              }
            }
            ''')

        when:
        def jvmLib = succeeds(":jvm-lib:properties")

        then:
        jvmLib.output.contains("group: org.example.jvm")
        jvmLib.output.contains("version: 1.2.3")

        when:
        def kmpLib = succeeds(":kmp-lib:properties")

        then:
        kmpLib.output.contains("group: org.example.kmp")
        kmpLib.output.contains("version: 4.5.6")
    }
}
