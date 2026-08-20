package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class DefaultsIntegTest extends AbstractEcosystemTest {

    def "settings defaults reach every project"() {
        given:
        // javaVersion comes ONLY from the settings-stratum default; the scripts omit it.
        writeSettings(["lib-a", "lib-b"], '''\
              defaults [
                HasJavaTarget { javaVersion 17 }
              ]''')
        file("lib-a/build.gradle.xdcl", "javaLibrary {}\n")
        file("lib-a/src/main/java/org/example/A.java", "package org.example;\n\npublic class A {}\n")
        file("lib-b/build.gradle.xdcl", "javaLibrary {}\n")
        file("lib-b/src/main/java/org/example/B.java", "package org.example;\n\npublic class B {}\n")

        when:
        def result = succeeds(":lib-a:compileJava", ":lib-b:compileJava")

        then:
        result.task(":lib-a:compileJava").outcome == SUCCESS
        result.task(":lib-b:compileJava").outcome == SUCCESS
    }

    def "written testing block pins the junit version"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            javaLibrary {
              testing {
                suites [
                  test: {
                    junitJupiterVersion "5.10.2"
                    dependencies {
                      runtimeOnly ["org.slf4j:slf4j-simple:2.0.13"]
                    }
                  }
                ]
              }
            }
            ''')

        when:
        def result = succeeds(":lib:dependencies", "--configuration", "testRuntimeClasspath")

        then:
        result.output.contains("org.junit.jupiter:junit-jupiter:5.10.2")
        result.output.contains("org.slf4j:slf4j-simple:2.0.13")
    }
}
