package local.kmp;

import org.gradle.api.Project;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import local.common.BasicDependencies;
import local.common.JvmSupport;
import local.common.LibraryDependencies;
import org.jetbrains.kotlin.gradle.dsl.JvmTarget;
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension;
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet;
import org.jetbrains.kotlin.gradle.plugin.KotlinTarget;
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinJvmCompilation;
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget;
import org.jetbrains.kotlin.gradle.targets.jvm.tasks.KotlinJvmTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The configuration of the targets of a Kotlin Multiplatform project, for the root's reactions of this plugin.
 */
final class KotlinSupport {

    private KotlinSupport() {
    }

    static KotlinSourceSet mainSourceSet(KotlinTarget target) {
        return target.getCompilations().getByName("main").getDefaultSourceSet();
    }

    static void linkSourceSetDependencies(Project project, KotlinSourceSet sourceSet, LibraryDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getApiConfigurationName(), dependencies.api().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    static void linkSourceSetDependencies(Project project, KotlinSourceSet sourceSet, BasicDependencies dependencies) {
        JvmSupport.addDependencies(project, sourceSet.getImplementationConfigurationName(), dependencies.implementation().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getCompileOnlyConfigurationName(), dependencies.compileOnly().getOrElse(List.of()));
        JvmSupport.addDependencies(project, sourceSet.getRuntimeOnlyConfigurationName(), dependencies.runtimeOnly().getOrElse(List.of()));
    }

    /**
     * Sets the bytecode version of the Kotlin and the Java classes of {@code target} to {@code jdkVersion}. A caller
     * calls it after the last compilation of {@code target} is created, since it sets the Java release only on the
     * compilations that exist.
     *
     * <p>Without it, both compilers would target the version of the JDK that runs Gradle. On a JDK newer than Kotlin
     * supports, such as JDK 25 with Kotlin 2.2.21, Kotlin falls back to an older target. Its check that the Java and
     * the Kotlin targets match then fails the build.
     */
    static void configureJvmTarget(KotlinJvmTarget target, int jdkVersion) {
        target.getCompilerOptions().getJvmTarget()
                .set(JvmTarget.Companion.fromTarget(String.valueOf(jdkVersion)));
        for (KotlinJvmCompilation compilation : new ArrayList<>(target.getCompilations())) {
            TaskProvider<? extends JavaCompile> compileJava = compilation.getCompileJavaTaskProvider();
            if (compileJava != null) {
                compileJava.configure(task -> task.getOptions().getRelease().set(jdkVersion));
            }
        }
    }

    /**
     * Disables the {@code jvmRun} task of {@code project}, when it exists at the call. The Kotlin Gradle plugin (KGP)
     * registers {@code jvmRun} for every jvm target, also in a library.
     *
     * <p>TODO: Disable the {@code jvmRun} task of a library. Today KGP registers it at its {@code FinaliseDsl} stage,
     * after the evaluation of the build script, which runs the reactions. This function then finds no {@code jvmRun}
     * task.
     */
    static void disableJvmRun(Project project) {
        if (project.getTasks().getNames().contains("jvmRun")) {
            project.getTasks().named("jvmRun").configure(task -> task.setEnabled(false));
        }
    }

    /**
     * Configures the {@code jvmTest} source set and task of {@code target} from {@code testing}, and creates each
     * custom suite that {@code testing} declares. The {@code jvmTest} task runs on the JUnit Platform.
     */
    static void linkJvmTesting(Project project, KotlinMultiplatformExtension kotlin,
                               KotlinJvmTarget target, KmpJvmTesting testing) {
        BasicDependencies dependencies = testing.dependencies().getOrNull();
        if (dependencies != null) {
            linkSourceSetDependencies(project, kotlin.getSourceSets().getByName("jvmTest"), dependencies);
        }

        if (project.getTasks().getNames().contains("jvmTest")) {
            project.getTasks().named("jvmTest", KotlinJvmTest.class)
                    .configure(KotlinJvmTest::useJUnitPlatform);
        }

        for (Map.Entry<String, Provider<KmpTestSuite>> entry : Map.of(
                "unitTest", testing.unitTest(),
                "functionalTest", testing.functionalTest()).entrySet()) {
            KmpTestSuite declared = entry.getValue().getOrNull();
            if (declared != null) {
                createTestSuite(project, target, entry.getKey(), declared);
            }
        }
    }

    /**
     * Creates the custom suite {@code name} of {@code target}: a compilation associated with the {@code test}
     * compilation, and its test task, which {@code jvmTest} depends on.
     */
    private static void createTestSuite(Project project, KotlinJvmTarget target,
                                        String name, KmpTestSuite declared) {
        String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);

        Directory sourceRoot = project.getLayout().getProjectDirectory()
                .dir(declared.sourceRoot().getOrElse("src/jvm" + capitalized));

        // Deliberate: this code creates the compilation of the suite, and does not register it. `register` does not
        // work on the compilations container of the Kotlin Gradle plugin.
        KotlinJvmCompilation suiteCompilation = target.getCompilations()
                .create("suite" + capitalized + "Compilation", compilation -> {
                    compilation.associateWith(target.getCompilations().getByName("test"));
                    compilation.getDefaultSourceSet().getKotlin().srcDir(sourceRoot);
                    BasicDependencies dependencies = declared.dependencies().getOrNull();
                    if (dependencies != null) {
                        linkSourceSetDependencies(project, compilation.getDefaultSourceSet(), dependencies);
                    }
                });

        TaskProvider<KotlinJvmTest> suiteTask = project.getTasks()
                .register("suite" + capitalized + "Test", KotlinJvmTest.class, task -> {
                    task.setTargetName(target.getName());
                    task.useJUnitPlatform();
                    task.dependsOn(suiteCompilation.getCompileTaskProvider());
                    task.setTestClassesDirs(suiteCompilation.getOutput().getClassesDirs());
                    ConfigurableFileCollection classpath = project.getObjects().fileCollection();
                    classpath.from(suiteCompilation.getOutput().getAllOutputs());
                    classpath.from(project.getConfigurations()
                            .getByName(suiteCompilation.getRuntimeDependencyConfigurationName()));
                    task.setClasspath(classpath);
                });

        project.getTasks().named("jvmTest").configure(task -> task.dependsOn(suiteTask));
    }
}
