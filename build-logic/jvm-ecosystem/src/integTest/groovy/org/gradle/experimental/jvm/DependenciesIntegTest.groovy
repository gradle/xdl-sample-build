package org.gradle.experimental.jvm

import org.gradle.experimental.common.AbstractEcosystemTest

class DependenciesIntegTest extends AbstractEcosystemTest {

    def "all three declaration forms resolve"() {
        given:
        writeDefaultSettings(["app", "utilities", "list"])
        file("app/build.gradle.xdcl", '''
            javaApplication {
              mainClass "org.example.app.App"
              dependencies {
                implementation [
                  "org.apache.commons:commons-text:1.11.0",
                  :utilities,
                  { project ":list" }
                ]
              }
            }
            ''')
        file("app/src/main/java/org/example/app/App.java", '''
            package org.example.app;

            import org.apache.commons.text.WordUtils;
            import org.example.list.LinkedList;
            import org.example.utilities.StringUtils;

            public class App {
                public static void main(String[] args) {
                    LinkedList l = new LinkedList();
                    l.add(StringUtils.join(java.util.List.of(WordUtils.capitalize("hello"))));
                    System.out.println(l.size());
                }
            }
            ''')
        file("utilities/build.gradle.xdcl", "javaLibrary {}\n")
        file("utilities/src/main/java/org/example/utilities/StringUtils.java", '''
            package org.example.utilities;

            import java.util.List;

            public class StringUtils {
                public static String join(List<String> parts) {
                    return String.join(" ", parts);
                }
            }
            ''')
        file("list/build.gradle.xdcl", "javaLibrary {}\n")
        file("list/src/main/java/org/example/list/LinkedList.java", '''
            package org.example.list;

            import java.util.ArrayList;

            public class LinkedList {
                private final ArrayList<String> items = new ArrayList<>();

                public void add(String item) {
                    items.add(item);
                }

                public int size() {
                    return items.size();
                }
            }
            ''')

        expect:
        succeeds(":app:compileJava")
    }

    def "configurations receive the right dependencies"() {
        given:
        writeDefaultSettings(["lib"])
        file("lib/build.gradle.xdcl", '''
            javaLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
                implementation ["org.apache.commons:commons-text:1.11.0"]
                compileOnly ["com.google.code.findbugs:jsr305:3.0.2"]
                runtimeOnly ["org.slf4j:slf4j-simple:2.0.13"]
              }
            }
            ''')

        when:
        def compile = succeeds(":lib:dependencies", "--configuration", "compileClasspath")

        then:
        compile.output.contains("org.apache.commons:commons-lang3:3.14.0")
        compile.output.contains("org.apache.commons:commons-text:1.11.0")
        compile.output.contains("com.google.code.findbugs:jsr305:3.0.2")
        !compile.output.contains("org.slf4j:slf4j-simple") // runtimeOnly is not on the compile classpath

        when:
        def runtime = succeeds(":lib:dependencies", "--configuration", "runtimeClasspath")

        then:
        runtime.output.contains("org.slf4j:slf4j-simple:2.0.13")
        !runtime.output.contains("com.google.code.findbugs:jsr305") // compileOnly is not on the runtime classpath
    }
}
