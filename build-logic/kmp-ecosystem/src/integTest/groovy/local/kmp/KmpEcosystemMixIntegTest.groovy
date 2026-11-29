package local.kmp

import local.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * The configuration of a Java library and a Kotlin JVM library, in a build that applies the JVM and the Kotlin
 * Multiplatform ecosystem plugins. The plugin descriptors of both plugins bind the trait reactions of
 * {@code local.common}. Gradle registers each of these reactions once.
 */
class KmpEcosystemMixIntegTest extends AbstractEcosystemTest {

    @Override
    protected List<String> pluginIds() {
        ['local.jvm-ecosystem', 'local.kmp-ecosystem']
    }

    def "applying both ecosystem plugins configures a java and a kotlin project side by side"() {
        given:
        writeDefaultSettings(["java-lib", "kotlin-lib"])
        file("java-lib/build.gradle.xdl", '''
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
        file("kotlin-lib/build.gradle.xdl", '''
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
        def deps = succeeds(":java-lib:dependencies", "--configuration", "compileClasspath")

        then:
        deps.output.contains("org.apache.commons:commons-lang3:3.14.0")
    }
}
