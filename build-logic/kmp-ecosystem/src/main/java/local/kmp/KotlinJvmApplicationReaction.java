package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

/**
 * The root's reaction of a project whose root is {@link KotlinJvmApplication}. It applies the {@code application}
 * and the Kotlin JVM plugins. The trait reactions that configure the main class, the JVM arguments, the toolchain, the
 * dependencies and the test suites wait for {@code application} or {@code java}.
 */
public class KotlinJvmApplicationReaction implements Reaction<KotlinJvmApplication, Project> {

    @Override
    public void on(KotlinJvmApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        context.getPluginManager().apply("org.jetbrains.kotlin.jvm");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
