package org.gradle.experimental.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.LibraryDependencies;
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
        LibraryDependencies commonDependencies = data.dependencies().getOrNull();
        if (commonDependencies != null) {
            KotlinSupport.linkSourceSetDependencies(context,
                    kotlin.getSourceSets().getByName("commonMain"), commonDependencies);
        }

        KmpLibraryTargets targets = data.targets();

        KmpLibraryJvmTarget jvm = targets.jvm().getOrNull();
        if (jvm != null) {
            KotlinJvmTarget target = kotlin.jvm("jvm");
            LibraryDependencies dependencies = jvm.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
            Integer jdkVersion = jvm.jdkVersion().getOrNull();
            if (jdkVersion != null) {
                KotlinSupport.configureJvmTarget(target, jdkVersion);
            }
            KmpJvmTesting testing = jvm.testing().getOrNull();
            if (testing != null) {
                KotlinSupport.linkJvmTesting(context, kotlin, target, testing);
            }
        }

        KmpLibraryNodeJsTarget nodeJs = targets.nodeJs().getOrNull();
        if (nodeJs != null) {
            KotlinJsTargetDsl target = kotlin.js("nodeJs");
            target.nodejs();
            LibraryDependencies dependencies = nodeJs.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
        }

        KmpLibraryNativeTarget macOsArm64 = targets.macOsArm64().getOrNull();
        if (macOsArm64 != null) {
            KotlinNativeTarget target = kotlin.macosArm64("macOsArm64");
            LibraryDependencies dependencies = macOsArm64.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
        }

        KotlinSupport.disableJvmRun(context);
    }
}
