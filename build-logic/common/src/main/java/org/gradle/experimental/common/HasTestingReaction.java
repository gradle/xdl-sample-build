package org.gradle.experimental.common;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Configures the declared test suites: junit version and per-suite dependencies.
 * Applies no plugin itself — it reacts once the template's reaction has applied one.
 */
public class HasTestingReaction implements Reaction<HasTesting, Project> {

    @Override
    public void on(HasTesting data, Project context, ReactionScope scope) {
        Testing testing = data.testing().getOrNull();
        if (testing != null) {
            JvmSupport.requirePlugin(context, "java", "HasTesting");
            JvmSupport.linkTestSuites(context, testing);
        }
    }
}
