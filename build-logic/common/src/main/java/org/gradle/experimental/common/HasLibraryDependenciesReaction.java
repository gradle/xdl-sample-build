package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Maps a library component's dependencies onto the main sourceset's configurations.
 * Applies no plugin itself — api needs java-library, which the library templates apply.
 */
public class HasLibraryDependenciesReaction implements Reaction<HasLibraryDependencies, Project> {

    @Override
    public void on(HasLibraryDependencies data, Project context, ReactionScope scope) {
        LibraryDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.requirePlugin(context, "java-library", "HasLibraryDependencies");
            JvmSupport.linkMainDependencies(context, dependencies);
        }
    }
}
