package local.jvm;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

/**
 * The root's reaction of a {@code javaApplication} project. It applies the plugin that trait reactions of the
 * project configure ({@link local.common.PluginSupport#whenPluginApplied}).
 */
public class JavaApplicationReaction implements Reaction<JavaApplication, Project> {

    @Override
    public void on(JavaApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
