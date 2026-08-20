package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Copies the declared group/version onto the project. Needs no plugin, so there
 * is no hasPlugin gate.
 */
public class HasGroupAndVersionReaction implements Reaction<HasGroupAndVersion, Project> {

    @Override
    public void on(HasGroupAndVersion data, Project context, ReactionScope scope) {
        String group = data.group().getOrNull();
        if (group != null) {
            context.setGroup(group);
        }
        String version = data.version().getOrNull();
        if (version != null) {
            context.setVersion(version);
        }
    }
}
