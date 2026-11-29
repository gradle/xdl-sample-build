package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * Configures the declared test suites: junit version and per-suite dependencies.
 * Applies no plugin itself: the wiring waits until the root's reaction applies java.
 */
public class HasTestingReaction implements Reaction<HasTesting, Project> {

    @Override
    public void on(HasTesting data, Project context, ReactionScope scope) {
        Testing testing = data.testing().getOrNull();
        if (testing != null) {
            PluginSupport.whenPluginApplied(context, "java", "HasTesting", () ->
                    JvmSupport.linkTestSuites(context, testing));
        }
    }
}
