package local.buildlogic;

import org.gradle.api.Project;
import org.gradle.api.artifacts.dsl.DependencyHandler;
import org.gradle.api.provider.Provider;
import org.gradle.xdl.ecosystem.common.dsl.DependencyDeclaration;
import org.gradle.xdl.ecosystem.common.dsl.ProjectDependencyDeclaration;

import java.util.List;
import java.util.Map;

/** Adds the dependencies that a build file declares, as `declarativePlugins` does for its own. */
final class Declarations {

    private Declarations() {
    }

    /** Adds each of {@code declarations} to {@code configuration}. */
    static void addAll(Project project, String configuration, Provider<List<DependencyDeclaration>> declarations) {
        DependencyHandler dependencies = project.getDependencies();
        for (DependencyDeclaration declaration : declarations.getOrElse(List.of())) {
            dependencies.add(configuration, notation(declaration, dependencies));
        }
    }

    /** Adds each of {@code declarations}, which can name test fixtures, to {@code configuration}. */
    static void addAllTest(Project project, String configuration, Provider<List<TestDependencyDeclaration>> declarations) {
        DependencyHandler dependencies = project.getDependencies();
        for (TestDependencyDeclaration declaration : declarations.getOrElse(List.of())) {
            dependencies.add(configuration, notation(declaration, dependencies));
        }
    }

    private static Object notation(DependencyDeclaration declaration, DependencyHandler dependencies) {
        if (declaration instanceof ProjectDependencyDeclaration project) {
            return project(project, dependencies);
        }
        return ((DependencyDeclaration.StringValue) declaration).value();
    }

    private static Object notation(TestDependencyDeclaration declaration, DependencyHandler dependencies) {
        if (declaration instanceof TestFixturesDependencyDeclaration fixtures) {
            return dependencies.testFixtures(dependencies.project(Map.of("path", fixtures.testFixtures().get())));
        }
        if (declaration instanceof TestDependencyDeclaration.ProjectDependencyDeclarationValue project) {
            return project(project.value(), dependencies);
        }
        return ((TestDependencyDeclaration.StringValue) declaration).value();
    }

    private static Object project(ProjectDependencyDeclaration declaration, DependencyHandler dependencies) {
        return dependencies.project(Map.of("path", declaration.project().get()));
    }
}
