package org.gradle.experimental.android

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class AndroidKotlinSerializationIntegTest extends AbstractAndroidEcosystemTest {

    def "serializable class compiles with the serialization plugin"() {
        given:
        writeAndroidDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              kotlinSerialization {
                jsonEnabled true
              }
            }
            ''')
        file("lib/src/main/kotlin/org/example/lib/Payload.kt", '''
            package org.example.lib

            import kotlinx.serialization.Serializable
            import kotlinx.serialization.json.Json
            import kotlinx.serialization.encodeToString

            @Serializable
            data class Payload(val id: Int, val name: String)

            fun encode(payload: Payload): String = Json.encodeToString(payload)
            ''')

        when:
        def result = succeeds(":lib:assembleDebug")

        then:
        result.task(":lib:assembleDebug").outcome == SUCCESS
    }
}
