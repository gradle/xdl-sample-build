package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * Maps a library component's dependencies onto the main sourceset's configurations.
 * Applies no plugin itself — api needs java-library, which the library roots apply.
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
