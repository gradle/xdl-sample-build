package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.PluginSupport;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;

/**
 * Applies the declared Kotlin language/api version to every source set.
 * Applies no plugin itself: the wiring waits until the root's reaction applies
 * Kotlin Multiplatform, and reaches the source sets of the targets that the
 * root's reaction adds afterwards through configureEach.
 */
public class HasKotlinLanguageVersionReaction implements Reaction<HasKotlinLanguageVersion, Project> {

    @Override
    public void on(HasKotlinLanguageVersion data, Project context, ReactionScope scope) {
        String version = data.languageVersion().getOrNull();
        if (version == null) {
            return;
        }
        PluginSupport.whenPluginApplied(context, "org.jetbrains.kotlin.multiplatform", "HasKotlinLanguageVersion", () ->
                context.getExtensions().getByType(KotlinMultiplatformExtension.class)
                        .getSourceSets().configureEach(sourceSet -> {
                            sourceSet.getLanguageSettings().setLanguageVersion(version);
                            sourceSet.getLanguageSettings().setApiVersion(version);
                        }));
    }
}
