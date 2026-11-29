package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.PluginSupport;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;

/**
 * The trait reaction of {@link HasKotlinLanguageVersion}, which sets the language version and the API version of each
 * Kotlin source set to {@code languageVersion}. It waits for the Kotlin Multiplatform plugin, which the root's reaction
 * applies ({@link PluginSupport#whenPluginApplied}).
 */
public class HasKotlinLanguageVersionReaction implements Reaction<HasKotlinLanguageVersion, Project> {

    @Override
    public void on(HasKotlinLanguageVersion data, Project context, ReactionScope scope) {
        String version = data.languageVersion().getOrNull();
        if (version == null) {
            return;
        }
        // The root's reaction adds its targets, and their source sets, after it applies the plugin.
        PluginSupport.whenPluginApplied(context, "org.jetbrains.kotlin.multiplatform", "HasKotlinLanguageVersion", () ->
                context.getExtensions().getByType(KotlinMultiplatformExtension.class)
                        .getSourceSets().configureEach(sourceSet -> {
                            sourceSet.getLanguageSettings().setLanguageVersion(version);
                            sourceSet.getLanguageSettings().setApiVersion(version);
                        }));
    }
}
