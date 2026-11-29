package local.jvm;

import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;
import local.common.LibraryDependencies;
import local.common.Testing;

import java.util.Map;

/**
 * The root's reaction of a {@code jvmLibrary} project. It applies the plugin that trait reactions of the project
 * configure ({@link local.common.PluginSupport#whenPluginApplied}). The source set of each target inherits the
 * dependencies of the component, which {@link local.common.HasLibraryDependenciesReaction} adds to {@code main}.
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
            MultiTargetSupport.extendConfiguration(context,
                    sourceSet.getApiConfigurationName(), commonSources.getApiConfigurationName());
            Testing testing = target.testing().getOrNull();
            if (testing != null) {
                MultiTargetSupport.linkTargetTesting(context, version, sourceSet, testing);
            }
        });
    }
}
