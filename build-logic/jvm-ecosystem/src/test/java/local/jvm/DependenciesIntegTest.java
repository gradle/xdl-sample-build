package local.jvm;

import local.common.AbstractEcosystemTest;
import org.junit.jupiter.api.Test;

/**
 * The dependencies of a JVM component: the three forms of a declaration, and the configuration that each property
 * of {@code dependencies} fills ({@link local.common.JvmSupport}).
 */
class DependenciesIntegTest extends AbstractEcosystemTest {

    @Test
    void all_three_declaration_forms_resolve() {
        // given
        writeDefaultSettings("app", "utilities", "list");
        file("app/build.gradle.xdl", """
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
            """);
        file("app/src/main/java/org/example/app/App.java", """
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
            """);
        file("utilities/build.gradle.xdl", "javaLibrary {}\n");
        file("utilities/src/main/java/org/example/utilities/StringUtils.java", """
            package org.example.utilities;

            import java.util.List;

            public class StringUtils {
                public static String join(List<String> parts) {
                    return String.join(" ", parts);
                }
            }
            """);
        file("list/build.gradle.xdl", "javaLibrary {}\n");
        file("list/src/main/java/org/example/list/LinkedList.java", """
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
            """);

        // expect
        succeeds(":app:compileJava");
    }

    @Test
    void configurations_receive_the_right_dependencies() {
        // given
        writeDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            javaLibrary {
              dependencies {
                api ["org.apache.commons:commons-lang3:3.14.0"]
                implementation ["org.apache.commons:commons-text:1.11.0"]
                compileOnly ["com.google.code.findbugs:jsr305:3.0.2"]
                runtimeOnly ["org.slf4j:slf4j-simple:2.0.13"]
              }
            }
            """);

        // when
        var compile = succeeds(":lib:dependencies", "--configuration", "compileClasspath");

        // then
        assertOutputContains(compile, "org.apache.commons:commons-lang3:3.14.0");
        assertOutputContains(compile, "org.apache.commons:commons-text:1.11.0");
        assertOutputContains(compile, "com.google.code.findbugs:jsr305:3.0.2");
        assertOutputDoesNotContain(compile, "org.slf4j:slf4j-simple"); // the `runtimeOnly` dependency

        // when
        var runtime = succeeds(":lib:dependencies", "--configuration", "runtimeClasspath");

        // then
        assertOutputContains(runtime, "org.slf4j:slf4j-simple:2.0.13");
        assertOutputDoesNotContain(runtime, "com.google.code.findbugs:jsr305"); // the `compileOnly` dependency
    }
}
