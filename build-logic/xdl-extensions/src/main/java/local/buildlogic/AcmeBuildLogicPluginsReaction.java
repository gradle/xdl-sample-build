package local.buildlogic;

import org.gradle.api.NamedDomainObjectProvider;
import org.gradle.api.Project;
import org.gradle.api.artifacts.DependencyScopeConfiguration;
import org.gradle.api.artifacts.component.ProjectComponentIdentifier;
import org.gradle.api.attributes.Usage;
import org.gradle.api.file.FileCollection;
import org.gradle.api.invocation.Gradle;
import org.gradle.api.plugins.jvm.JvmTestSuite;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.testing.Test;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.testing.base.TestingExtension;

import java.io.File;
import java.util.List;

/**
 * Configures a module of {@code build-logic} that builds XDL Gradle plugins, the ecosystem plugins: a
 * {@code declarativePlugins} project that activates {@code acmeBuildLogicPlugins}. The module publishes its plugins to its
 * {@link TestRepository test repository}. Its tests run on JUnit Jupiter, and each test writes a test build, which
 * TestKit runs. The test builds resolve the plugins from the test repositories of:
 * <ul>
 *     <li>this module,</li>
 *     <li>the project dependencies of the test runtime classpath, such as the library that the plugins depend on,</li>
 *     <li>the projects of {@value #TEST_BUILD_PLUGINS_CONFIGURATION_NAME}, whose plugins the test builds also apply.</li>
 * </ul>
 * The test task gives the test builds these repositories, and the version of the plugins, in system properties.
 * The plugins of all the modules have the version of this module.
 */
public class AcmeBuildLogicPluginsReaction implements Reaction<AcmeBuildLogicPlugins, Project> {

    /** The dependencies on the modules whose plugins the test builds also apply. */
    static final String TEST_BUILD_PLUGINS_CONFIGURATION_NAME = "testBuildPlugins";

    @Override
    public void on(AcmeBuildLogicPlugins data, Project project, ReactionScope scope) {
        // After the reaction of `declarativePlugins`, which applies `java-gradle-plugin`.
        project.getPluginManager().withPlugin("java-gradle-plugin", javaGradlePlugin -> configure(data, project));
    }

    private static void configure(AcmeBuildLogicPlugins data, Project project) {
        TestRepository.configure(project);

        NamedDomainObjectProvider<DependencyScopeConfiguration> testBuildPlugins = project.getConfigurations()
            .dependencyScope(TEST_BUILD_PLUGINS_CONFIGURATION_NAME, configuration -> configuration.setDescription(
                "The modules whose plugins the test builds also apply."));
        // The test runtime classpath gets the modules of `testBuildPlugins` in its graph, which has the attributes of
        // a Gradle plugin. The tests do not use their classes.
        project.getConfigurations().named("testRuntimeOnly", configuration -> configuration.extendsFrom(testBuildPlugins.get()));
        Provider<AcmeBuildLogicPluginsDependencies> dependencies = data.dependencies();
        Declarations.addAll(project, TEST_BUILD_PLUGINS_CONFIGURATION_NAME,
            dependencies.flatMap(AcmeBuildLogicPluginsDependencies::testBuildPlugins));
        Declarations.addAllTest(project, "testImplementation",
            dependencies.flatMap(AcmeBuildLogicPluginsDependencies::testImplementation));

        project.getExtensions().getByType(TestingExtension.class).getSuites()
            .named("test", JvmTestSuite.class, JvmTestSuite::useJUnitJupiter);

        TestRepositoriesArguments repositories = project.getObjects().newInstance(TestRepositoriesArguments.class);
        repositories.getRepositories().from(
            project.files(TestRepository.directory(project)).builtBy(TestRepository.PUBLISH_TASK_NAME),
            testRepositoriesOfProjectDependencies(project)
        );

        JavaToolchainService toolchains = project.getExtensions().getByType(JavaToolchainService.class);
        TestJavaInstallationsArguments installations = project.getObjects().newInstance(TestJavaInstallationsArguments.class);
        for (int version : data.testJavaVersions().getOrElse(List.of())) {
            installations.getLaunchers().add(toolchains.launcherFor(spec -> spec.getLanguageVersion().set(JavaLanguageVersion.of(version))));
        }

        Gradle gradle = project.getGradle();
        project.getTasks().named("test", Test.class, test -> {
            test.getJvmArgumentProviders().add(repositories);
            test.getJvmArgumentProviders().add(installations);
            test.systemProperty("xdl.plugin.version", project.getVersion().toString());
            // TestKit runs the test builds with the distribution that runs this build, since their `.gradle.xdl`
            // scripts require a Gradle distribution with XDL.
            test.systemProperty("xdl.gradle.home", gradle.getGradleHomeDir().getAbsolutePath());
            // The test builds of the ecosystem plugins share one TestKit Gradle user home, in the Gradle user home of
            // this build, which CI caches. TestKit's default, under `build/`, starts empty on CI.
            test.systemProperty("org.gradle.testkit.dir",
                new File(gradle.getGradleUserHomeDir(), "xdl-sample-build-testkit").getAbsolutePath());
        });
    }

    /**
     * The test repositories of the projects in the graph of the test runtime classpath. For each project, the view
     * selects again, from the variants of the project, the one that exposes its test repository.
     */
    private static FileCollection testRepositoriesOfProjectDependencies(Project project) {
        return project.getConfigurations().getByName("testRuntimeClasspath").getIncoming().artifactView(view -> {
            view.withVariantReselection();
            view.componentFilter(component -> component instanceof ProjectComponentIdentifier);
            view.attributes(attributes ->
                attributes.attribute(Usage.USAGE_ATTRIBUTE, project.getObjects().named(Usage.class, TestRepository.USAGE))
            );
        }).getFiles();
    }
}
