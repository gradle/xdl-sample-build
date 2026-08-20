package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

class GroupAndVersionIntegTest extends AbstractEcosystemTest {

    def "group and version reach the project for jvm templates"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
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
