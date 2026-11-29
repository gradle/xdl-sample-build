package local.common;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

/**
 * Shared wiring for every single-target component: the toolchain follows
 * {@code javaVersion}. Applies no plugin itself: the wiring waits until the
 * root's reaction applies java.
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
