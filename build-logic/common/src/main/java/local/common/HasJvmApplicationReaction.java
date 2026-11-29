package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

import java.util.List;

/**
 * The reaction that sets the main class and the default JVM arguments of a {@link HasJvmApplication} component. It
 * waits for the {@code application} plugin; see {@link PluginSupport#whenPluginApplied}.
 */
public class HasJvmApplicationReaction implements Reaction<HasJvmApplication, Project> {

    @Override
    public void on(HasJvmApplication data, Project context, ReactionScope scope) {
        PluginSupport.whenPluginApplied(context, "application", "HasJvmApplication", () -> {
            org.gradle.api.plugins.JavaApplication application =
                    context.getExtensions().getByType(org.gradle.api.plugins.JavaApplication.class);
            application.getMainClass().set(data.mainClass());
            application.setApplicationDefaultJvmArgs(data.jvmArguments().getOrElse(List.of()));
        });
    }
}
