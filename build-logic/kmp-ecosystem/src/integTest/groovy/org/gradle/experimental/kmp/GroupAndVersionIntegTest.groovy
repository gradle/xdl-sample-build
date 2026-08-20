package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.kmp-ecosystem']
    }

    def "group and version reach the project for kotlin templates"() {
        given:
        writeDefaultSettings(["jvm-lib", "kmp-lib"])
        file("jvm-lib/build.gradle.xdcl", '''
            kotlinJvmLibrary {
              group "org.example.jvm"
              version "1.2.3"
            }
            ''')
        file("kmp-lib/build.gradle.xdcl", '''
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
