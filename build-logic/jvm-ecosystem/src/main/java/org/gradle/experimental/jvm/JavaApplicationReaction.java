package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

/**
 * Reacts to the {@code javaApplication} template: applies the official application
 * plugin. The default test suite unconditionally uses JUnit Jupiter.
 */
public class JavaApplicationReaction implements Reaction<JavaApplication, Project> {

    @Override
    public void on(JavaApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
