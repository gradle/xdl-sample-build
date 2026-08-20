package org.gradle.experimental.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet;

/**
 * Applies the declared Kotlin language/api version to every source set. Runs
 * after the template reaction (template reactions dispatch first), so all
 * targets — and therefore all source sets — already exist and an eager loop
 * covers them.
 */
public class HasKotlinLanguageVersionReaction implements Reaction<HasKotlinLanguageVersion, Project> {

    @Override
    public void on(HasKotlinLanguageVersion data, Project context, ReactionScope scope) {
        String version = data.languageVersion().getOrNull();
        if (version == null) {
            return;
        }
        JvmSupport.requirePlugin(context, "org.jetbrains.kotlin.multiplatform", "HasKotlinLanguageVersion");
        KotlinMultiplatformExtension kotlin =
                context.getExtensions().getByType(KotlinMultiplatformExtension.class);
        for (KotlinSourceSet sourceSet : kotlin.getSourceSets()) {
            sourceSet.getLanguageSettings().setLanguageVersion(version);
            sourceSet.getLanguageSettings().setApiVersion(version);
        }
    }
}
