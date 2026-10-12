package org.gradle.experimental.kmp;

import kotlin.Unit;
import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.BasicDependencies;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl;
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget;
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * Reacts to the {@code kotlinApplication} template: applies the official Kotlin
 * Multiplatform plugin, creates the declared targets, wires dependencies and the
 * run entry points, and registers the aggregate {@code runAll} task. All wiring
 * is eager.
 */
public class KotlinApplicationReaction implements Reaction<KotlinApplication, Project> {

    @Override
    public void on(KotlinApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.multiplatform");
        KotlinMultiplatformExtension kotlin =
                context.getExtensions().getByType(KotlinMultiplatformExtension.class);

        // Common dependencies -> commonMain source set.
        BasicDependencies commonDependencies = data.dependencies().getOrNull();
        if (commonDependencies != null) {
            KotlinSupport.linkSourceSetDependencies(context,
                    kotlin.getSourceSets().getByName("commonMain"), commonDependencies);
        }

        KmpApplicationTargets targets = data.targets();
        List<Object> runTasks = new ArrayList<>();

        KmpApplicationJvmTarget jvm = targets.jvm().getOrNull();
        if (jvm != null) {
            KotlinJvmTarget target = kotlin.jvm("jvm");
            BasicDependencies dependencies = jvm.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
            Integer jdkVersion = jvm.jdkVersion().getOrNull();
            if (jdkVersion != null) {
                KotlinSupport.configureJvmTarget(target, jdkVersion);
            }
            String mainClass = jvm.mainClass().getOrNull();
            if (mainClass != null) {
                target.mainRun(run -> {
                    run.getMainClass().set(mainClass);
                    return Unit.INSTANCE;
                });
                runTasks.add("jvmRun"); // registered by KGP when mainRun is used
            }
            KmpJvmTesting testing = jvm.testing().getOrNull();
            if (testing != null) {
                KotlinSupport.linkJvmTesting(context, kotlin, target, testing);
            }
        }

        KmpApplicationNodeJsTarget nodeJs = targets.nodeJs().getOrNull();
        if (nodeJs != null) {
            KotlinJsTargetDsl target = kotlin.js("nodeJs");
            target.nodejs();
            BasicDependencies dependencies = nodeJs.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
        }

        KmpApplicationNativeTarget macOsArm64 = targets.macOsArm64().getOrNull();
        if (macOsArm64 != null) {
            KotlinNativeTarget target = kotlin.macosArm64("macOsArm64");
            BasicDependencies dependencies = macOsArm64.dependencies().getOrNull();
            if (dependencies != null) {
                KotlinSupport.linkSourceSetDependencies(context,
                        KotlinSupport.mainSourceSet(target), dependencies);
            }
            target.getBinaries().executable(executable ->
                    executable.entryPoint(macOsArm64.entryPoint().get()));
            // KGP's conventional run task for the debug executable of this target.
            runTasks.add("runDebugExecutableMacOsArm64");
        }

        if (!runTasks.isEmpty()) {
            context.getTasks().register("runAll", task -> {
                task.setGroup("application");
                task.setDescription("Runs the application on every runnable target.");
                task.dependsOn(runTasks.toArray());
            });
        }
    }
}
