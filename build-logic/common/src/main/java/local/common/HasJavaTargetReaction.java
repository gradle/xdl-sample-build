package local.common;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

/**
 * The reaction that sets the language version of the Java toolchain of a {@link HasJavaTarget} component to its
 * {@code javaVersion}. It waits for the {@code java} plugin; see {@link PluginSupport#whenPluginApplied}.
 */
public class HasJavaTargetReaction implements Reaction<HasJavaTarget, Project> {

    @Override
    public void on(HasJavaTarget data, Project context, ReactionScope scope) {
        PluginSupport.whenPluginApplied(context, "java", "HasJavaTarget", () ->
                context.getExtensions().getByType(JavaPluginExtension.class)
                        .getToolchain().getLanguageVersion()
                        .set(data.javaVersion().map(JavaLanguageVersion::of)));
    }
}
