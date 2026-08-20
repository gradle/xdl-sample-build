package org.gradle.experimental.kmp

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * Double-binding sanity check: both ecosystem plugins applied in one build bind
 * the shared common trait reactions twice; the wiring must stay idempotent.
 */
class KmpEcosystemMixIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['org.gradle.experimental.jvm-ecosystem', 'org.gradle.experimental.kmp-ecosystem']
    }

    def "applying both ecosystem plugins configures a java and a kotlin project side by side"() {
        given:
        writeDefaultSettings(["java-lib", "kotlin-lib"])
        file("java-lib/build.gradle.xdcl", '''
            javaLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
              }
            }
            ''')
        file("java-lib/src/main/java/org/example/JavaThing.java", '''
            package org.example;

            public class JavaThing {
                public String name() {
                    return "java";
                }
            }
            ''')
        file("kotlin-lib/build.gradle.xdcl", '''
            kotlinJvmLibrary {
              dependencies {
                implementation [{ project ":java-lib" }]
              }
            }
            ''')
        file("kotlin-lib/src/main/kotlin/org/example/KotlinThing.kt", '''
            package org.example

            class KotlinThing {
                fun name(): String = JavaThing().name() + "+kotlin"
            }
            ''')

        when:
        def result = succeeds(":java-lib:compileJava", ":kotlin-lib:compileKotlin")

        then:
        result.task(":java-lib:compileJava").outcome == SUCCESS
        result.task(":kotlin-lib:compileKotlin").outcome == SUCCESS

        when:
        // Shared dependency reactions are bound by both descriptors — the module
        // dependency must not be duplicated or misrouted.
        def deps = succeeds(":java-lib:dependencies", "--configuration", "compileClasspath")

        then:
        deps.output.contains("org.apache.commons:commons-lang3:3.14.0")
    }
}
