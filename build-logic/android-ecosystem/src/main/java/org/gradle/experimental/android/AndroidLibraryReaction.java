package org.gradle.experimental.android;

import com.android.build.api.dsl.LibraryExtension;
import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

import java.util.List;

/**
 * Reacts to the {@code androidLibrary} template: applies the official Android
 * library plugin (AGP 9, built-in Kotlin — no kotlin-android) and wires the
 * library-only surface. The shared surface rides AndroidSoftwareReaction.
 */
public class AndroidLibraryReaction implements Reaction<AndroidLibrary, Project> {

    @Override
    public void on(AndroidLibrary data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("com.android.library");

        LibraryExtension android = context.getExtensions().getByType(LibraryExtension.class);

        AndroidLibraryDependencies dependencies = data.dependencies().getOrNull();
        if (dependencies != null) {
            JvmSupport.addDependencies(context, "api", dependencies.api().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "implementation", dependencies.implementation().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "compileOnly", dependencies.compileOnly().getOrElse(List.of()));
            JvmSupport.addDependencies(context, "runtimeOnly", dependencies.runtimeOnly().getOrElse(List.of()));
            AndroidSupport.linkLintDependencies(context,
                    dependencies.lintChecks().getOrElse(List.of()),
                    dependencies.lintPublish().getOrElse(List.of()));
        }

        for (String path : data.consumerProguardFiles().getOrElse(List.of())) {
            android.getDefaultConfig().consumerProguardFile(path);
        }
        Boolean buildConfig = data.buildConfig().getOrNull();
        if (buildConfig != null) {
            android.getBuildFeatures().setBuildConfig(buildConfig);
        }
    }
}
