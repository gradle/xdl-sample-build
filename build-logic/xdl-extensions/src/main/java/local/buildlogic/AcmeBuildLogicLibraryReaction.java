package local.buildlogic;

import org.gradle.api.Project;
import org.gradle.api.component.AdhocComponentWithVariants;
import org.gradle.api.component.ConfigurationVariantDetails;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * Configures a library of {@code build-logic}, a {@code declarativePlugins} project that activates
 * {@code acmeBuildLogicLibrary}: its test fixtures in Groovy, and its publication to its test repository.
 * {@code declarativePlugins} publishes the Java component as {@code pluginMaven}.
 */
public class AcmeBuildLogicLibraryReaction implements Reaction<AcmeBuildLogicLibrary, Project> {

    @Override
    public void on(AcmeBuildLogicLibrary data, Project project, ReactionScope scope) {
        // After the reaction of `declarativePlugins`, which applies `java-gradle-plugin`.
        project.getPluginManager().withPlugin("java-gradle-plugin", javaGradlePlugin -> {
            project.getPluginManager().apply("groovy"); // compiles the test fixtures
            project.getPluginManager().apply("java-test-fixtures");
            TestRepository.configure(project);

            project.getDependencies().add("testFixturesApi", project.getDependencies().gradleTestKit());
            Declarations.addAll(project, "testFixturesCompileOnly",
                data.dependencies().flatMap(AcmeBuildLogicLibraryDependencies::testFixturesCompileOnly));

            // The test builds do not use the test fixtures.
            AdhocComponentWithVariants java = (AdhocComponentWithVariants) project.getComponents().getByName("java");
            java.withVariantsFromConfiguration(
                project.getConfigurations().getByName("testFixturesApiElements"), ConfigurationVariantDetails::skip);
            java.withVariantsFromConfiguration(
                project.getConfigurations().getByName("testFixturesRuntimeElements"), ConfigurationVariantDetails::skip);
        });
    }
}
