package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The reaction that adds the dependencies of a {@link HasApplicationDependencies} component to the configurations
 * of the main source set. It waits for the {@code java} plugin; see {@link PluginSupport#whenPluginApplied}.
 */
public class HasApplicationDependenciesReaction implements Reaction<HasApplicationDependencies, Project> {

    @Override
    public void on(HasApplicationDependencies data, Project context, ReactionScope scope) {
        BasicDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            PluginSupport.whenPluginApplied(context, "java", "HasApplicationDependencies", () ->
                    JvmSupport.linkMainDependencies(context, dependencies));
        }
    }
}
