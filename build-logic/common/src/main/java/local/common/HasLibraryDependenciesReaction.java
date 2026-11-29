package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The reaction that adds the dependencies of a {@link HasLibraryDependencies} component to the configurations of
 * the main source set. It waits for the {@code java-library} plugin; see {@link PluginSupport#whenPluginApplied}.
 */
public class HasLibraryDependenciesReaction implements Reaction<HasLibraryDependencies, Project> {

    @Override
    public void on(HasLibraryDependencies data, Project context, ReactionScope scope) {
        LibraryDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            PluginSupport.whenPluginApplied(context, "java-library", "HasLibraryDependencies", () ->
                    JvmSupport.linkMainDependencies(context, dependencies));
        }
    }
}
