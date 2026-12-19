package local.buildlogic;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/** Configures the root project of {@code build-logic}: its {@code check} runs the {@code check} of each module. */
public class AcmeRootReaction implements Reaction<AcmeRoot, Project> {

    @Override
    public void on(AcmeRoot data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        project.getTasks().named("check", check -> {
            for (Project child : project.getChildProjects().values()) {
                check.dependsOn(child.getPath() + ":check");
            }
        });
    }
}
