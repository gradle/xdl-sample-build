package org.gradle.experimental.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl;
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget;
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget;

/**
 * Reacts to the {@code kotlinLibrary} template: applies the official Kotlin
 * Multiplatform plugin, creates the declared targets, and wires dependencies
 * eagerly.
 */
public class KotlinLibraryReaction implements Reaction<KotlinLibrary, Project> {

    @Override
    public void on(KotlinLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.multiplatform");
        KotlinMultiplatformExtension kotlin =
                context.getExtensions().getByType(KotlinMultiplatformExtension.class);

        // Common dependencies -> commonMain source set.
        data.dependencies().ifPresent(dependencies ->
                KotlinSupport.linkSourceSetDependencies(context,
                        kotlin.getSourceSets().getByName("commonMain"), dependencies));

        KmpLibraryTargets targets = data.targets();

        targets.jvm().ifPresent(declared -> {
            KotlinJvmTarget target = kotlin.jvm("jvm");
            declared.dependencies().ifPresent(dependencies ->
                    KotlinSupport.linkSourceSetDependencies(context,
                            KotlinSupport.mainSourceSet(target), dependencies));
            Integer jdkVersion = declared.jdkVersion().getOrNull();
            if (jdkVersion != null) {
                KotlinSupport.configureJvmTarget(target, jdkVersion);
            }
            declared.testing().ifPresent(testing ->
                    KotlinSupport.linkJvmTesting(context, kotlin, target, testing));
        });

        targets.nodeJs().ifPresent(declared -> {
            KotlinJsTargetDsl target = kotlin.js("nodeJs");
            target.nodejs();
            declared.dependencies().ifPresent(dependencies ->
                    KotlinSupport.linkSourceSetDependencies(context,
                            KotlinSupport.mainSourceSet(target), dependencies));
        });

        targets.macOsArm64().ifPresent(declared -> {
            KotlinNativeTarget target = kotlin.macosArm64("macOsArm64");
            declared.dependencies().ifPresent(dependencies ->
                    KotlinSupport.linkSourceSetDependencies(context,
                            KotlinSupport.mainSourceSet(target), dependencies));
        });

        KotlinSupport.disableJvmRun(context);
    }
}
