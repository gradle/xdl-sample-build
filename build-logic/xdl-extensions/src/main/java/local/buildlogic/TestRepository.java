package local.buildlogic;

import org.gradle.api.Project;
import org.gradle.api.artifacts.type.ArtifactTypeDefinition;
import org.gradle.api.attributes.Usage;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.gradle.api.publish.PublishingExtension;

/**
 * The test repository of a module: a Maven repository in the build directory of the module, to which the module
 * publishes, and from which the test builds of the ecosystem plugins resolve the module. The module exposes the
 * directory of the repository in its {@value #ELEMENTS_CONFIGURATION_NAME} variant, which has the usage
 * {@value #USAGE}. Another module finds the test repositories of its project dependencies through that variant.
 */
final class TestRepository {

    /** The usage of the variant that holds the directory of the test repository. */
    static final String USAGE = "local-test-repository";

    static final String ELEMENTS_CONFIGURATION_NAME = "testRepositoryElements";

    /** The task that publishes all the publications of the module to its test repository. */
    static final String PUBLISH_TASK_NAME = "publishAllPublicationsToTestRepository";

    private TestRepository() {
    }

    static Provider<Directory> directory(Project project) {
        return project.getLayout().getBuildDirectory().dir("test-repo");
    }

    /** Declares the test repository of {@code project}, and the variant that exposes its directory. */
    static void configure(Project project) {
        project.getPluginManager().apply("maven-publish");
        Provider<Directory> directory = directory(project);
        project.getExtensions().getByType(PublishingExtension.class).getRepositories().maven(repository -> {
            repository.setName("test");
            repository.setUrl(directory);
        });
        project.getConfigurations().consumable(ELEMENTS_CONFIGURATION_NAME, elements -> {
            elements.setDescription("The directory of the test repository of this module.");
            elements.attributes(attributes ->
                attributes.attribute(Usage.USAGE_ATTRIBUTE, project.getObjects().named(Usage.class, USAGE))
            );
            elements.getOutgoing().artifact(directory, artifact -> {
                artifact.setType(ArtifactTypeDefinition.DIRECTORY_TYPE);
                artifact.builtBy(PUBLISH_TASK_NAME);
            });
        });
    }
}
