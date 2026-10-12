package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;
import org.gradle.experimental.common.LibraryDependencies;
import org.gradle.experimental.common.Testing;

import java.util.Map;

/**
 * Reacts to the {@code jvmLibrary} template: applies the official Java library
 * plugin and wires the multi-version target machinery. Common dependencies land
 * on the main (common) sourceset via the HasLibraryDependencies trait reaction.
 */
public class JvmLibraryReaction implements Reaction<JvmLibrary, Project> {

    @Override
    public void on(JvmLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("java-library");
        JvmSupport.useJUnitJupiterByDefault(context);

        SourceSet commonSources = context.getExtensions().getByType(JavaPluginExtension.class)
                .getSourceSets().getByName("main");
        MultiTargetSupport.setupCommonSourceSet(context, commonSources);

        Map<Integer, JvmTarget> targets = data.targets().get();
        MultiTargetSupport.linkMinimumToolchain(context, targets.keySet());

        targets.forEach((version, target) -> {
            SourceSet sourceSet = MultiTargetSupport.createTargetSourceSet(context, version, commonSources);
            LibraryDependencies dependencies = target.dependencies().getOrNull();
            if (dependencies != null) {
                MultiTargetSupport.linkSourceSetDependencies(context, sourceSet, dependencies);
            }
            // Per-target api extends the common api.
            MultiTargetSupport.extendConfiguration(context,
                    sourceSet.getApiConfigurationName(), commonSources.getApiConfigurationName());
            Testing testing = target.testing().getOrNull();
            if (testing != null) {
                MultiTargetSupport.linkTargetTesting(context, version, sourceSet, testing);
            }
        });
    }
}
