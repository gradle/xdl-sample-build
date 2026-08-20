package org.gradle.experimental.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

/**
 * Reacts to the {@code kotlinJvmApplication} template: applies the official
 * application and Kotlin JVM plugins. Main class, jvm arguments, toolchain,
 * dependencies and test suites all ride the shared trait reactions.
 */
public class KotlinJvmApplicationReaction implements Reaction<KotlinJvmApplication, Project> {

    @Override
    public void on(KotlinJvmApplication data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        context.getPluginManager().apply("org.jetbrains.kotlin.jvm");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
