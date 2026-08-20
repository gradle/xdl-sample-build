package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

/**
 * Reacts to the {@code javaLibrary} template: applies the official Java library
 * plugin. The default test suite unconditionally uses JUnit Jupiter.
 */
public class JavaLibraryReaction implements Reaction<JavaLibrary, Project> {

    @Override
    public void on(JavaLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("java-library");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
