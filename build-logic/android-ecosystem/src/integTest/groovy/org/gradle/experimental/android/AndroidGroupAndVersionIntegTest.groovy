package org.gradle.experimental.android

class AndroidGroupAndVersionIntegTest extends AbstractAndroidEcosystemTest {

    def "group and version reach the project for android roots"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              group "org.example.android"
              version "3.1.4"
            }
            ''')

        when:
        def result = succeeds(":lib:properties")

        then:
        result.output.contains("group: org.example.android")
        result.output.contains("version: 3.1.4")
    }
}
