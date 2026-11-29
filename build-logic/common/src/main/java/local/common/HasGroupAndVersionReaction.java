package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The reaction that sets the group and the version of a {@link HasGroupAndVersion} project. Unlike the other trait
 * reactions, it waits for no plugin, since the group and the version are properties of the project.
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
