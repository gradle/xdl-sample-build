package local.kmp;

import kotlin.Unit;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.BasicDependencies;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl;
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget;
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * The root's reaction of a project whose root is {@link KotlinApplication}. It applies the Kotlin Multiplatform plugin,
 * and adds the targets that the build author declares, with their dependencies and their tests. It registers
 * {@code runAll} over the run tasks of the targets, when a target has a run task.
 */
public class KotlinApplicationReaction implements Reaction<KotlinApplication, Project> {

    @Override
    public void on(KotlinApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.multiplatform");
        KotlinMultiplatformExtension kotlin =
                context.getExtensions().getByType(KotlinMultiplatformExtension.class);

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
            String mainClass = jvm.mainClass().getOrNull();
            if (mainClass != null) {
                target.mainRun(run -> {
                    run.getMainClass().set(mainClass);
                    return Unit.INSTANCE;
                });
                // The Kotlin Gradle plugin registers `jvmRun` later; see `KotlinSupport.disableJvmRun`.
                runTasks.add("jvmRun");
            }
            KmpJvmTesting testing = jvm.testing().getOrNull();
            if (testing != null) {
                KotlinSupport.linkJvmTesting(context, kotlin, target, testing);
            }
            // After the custom test suites exist; see `KotlinSupport.configureJvmTarget`.
            KotlinSupport.configureJvmTarget(target, jvm.jdkVersion().get());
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
            // The run task that the Kotlin Gradle plugin registers for the debug executable of this target.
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
