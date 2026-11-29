package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

/**
 * The root's reaction of a project whose root is {@link KotlinJvmLibrary}. It applies the Kotlin JVM and the
 * {@code java-library} plugins. The trait reactions that configure the toolchain, the dependencies and the test suites
 * wait for {@code java} or {@code java-library}.
 */
public class KotlinJvmLibraryReaction implements Reaction<KotlinJvmLibrary, Project> {

    @Override
    public void on(KotlinJvmLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.jvm");
        context.getPluginManager().apply("java-library");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
