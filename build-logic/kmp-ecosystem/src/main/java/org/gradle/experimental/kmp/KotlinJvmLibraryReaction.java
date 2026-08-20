package org.gradle.experimental.kmp;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

/**
 * Reacts to the {@code kotlinJvmLibrary} template: applies the official Kotlin JVM
 * plugin plus java-library (which supplies the api configuration the shared
 * HasLibraryDependencies wiring expects). Toolchain, dependencies and test suites
 * all ride the shared trait reactions — kotlin-jvm applies java underneath, so
 * their hasPlugin gates pass.
 */
public class KotlinJvmLibraryReaction implements Reaction<KotlinJvmLibrary, Project> {

    @Override
    public void on(KotlinJvmLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.jvm");
        context.getPluginManager().apply("java-library");
        JvmSupport.useJUnitJupiterByDefault(context);
    }
}
