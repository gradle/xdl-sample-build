package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

/**
 * Shared wiring for every single-target component: the toolchain follows
 * {@code javaVersion}. Applies no plugin itself — the template's reaction must
 * already have applied one.
 */
public class HasJavaTargetReaction implements Reaction<HasJavaTarget, Project> {

    @Override
    public void on(HasJavaTarget data, Project context, ReactionScope scope) {
        JvmSupport.requirePlugin(context, "java", "HasJavaTarget");
        context.getExtensions().getByType(JavaPluginExtension.class)
                .getToolchain().getLanguageVersion()
                .set(data.javaVersion().map(JavaLanguageVersion::of));
    }
}
