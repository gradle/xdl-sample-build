package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * Maps an application component's dependencies onto the main sourceset's
 * configurations (no api). Applies no plugin itself: the wiring waits until
 * the root's reaction applies java.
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
