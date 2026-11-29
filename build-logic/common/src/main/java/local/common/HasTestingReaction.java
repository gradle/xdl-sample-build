package local.common;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The reaction that configures the test suites of a {@link HasTesting} component. It waits for the {@code java}
 * plugin; see {@link PluginSupport#whenPluginApplied}.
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
