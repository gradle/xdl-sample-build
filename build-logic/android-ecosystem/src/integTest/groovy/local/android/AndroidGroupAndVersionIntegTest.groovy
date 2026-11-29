package local.android

/**
 * The group and the version that the {@code HasGroupAndVersion} trait gives an Android project. See
 * {@code HasGroupAndVersionReaction} in {@code :common}.
 */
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
