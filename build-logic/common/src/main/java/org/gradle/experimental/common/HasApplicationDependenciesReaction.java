package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Maps an application component's dependencies onto the main sourceset's
 * configurations (no api). Applies no plugin itself — it reacts once the
 * template's reaction has applied one.
 */
public class HasApplicationDependenciesReaction implements Reaction<HasApplicationDependencies, Project> {

    @Override
    public void on(HasApplicationDependencies data, Project context, ReactionScope scope) {
        BasicDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.requirePlugin(context, "java", "HasApplicationDependencies");
            JvmSupport.linkMainDependencies(context, dependencies);
        }
    }
}
