package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

import java.util.Map;

/**
 * Reacts to the {@code jvmApplication} template: applies the official application
 * plugin and wires the multi-version target machinery. Main class and common
 * dependencies land via the HasJvmApplication / HasApplicationDependencies trait
 * reactions.
 */
public class JvmApplicationReaction implements Reaction<JvmApplication, Project> {

    @Override
    public void on(JvmApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        JvmSupport.useJUnitJupiterByDefault(context);

        SourceSet commonSources = context.getExtensions().getByType(JavaPluginExtension.class)
                .getSourceSets().getByName("main");
        MultiTargetSupport.setupCommonSourceSet(context, commonSources);

        Map<Integer, JvmTarget> targets = data.targets().get();
        MultiTargetSupport.linkMinimumToolchain(context, targets.keySet());

        targets.forEach((version, target) -> {
            SourceSet sourceSet = MultiTargetSupport.createTargetSourceSet(context, version, commonSources);
            target.dependencies().ifPresent(dependencies ->
                    MultiTargetSupport.linkSourceSetDependencies(context, sourceSet, dependencies));
            target.testing().ifPresent(testing ->
                    MultiTargetSupport.linkTargetTesting(context, version, sourceSet, testing));
        });
    }
}
