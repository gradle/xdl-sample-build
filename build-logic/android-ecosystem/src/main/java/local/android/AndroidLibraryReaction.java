package local.android;

import com.android.build.api.dsl.LibraryExtension;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.JvmSupport;

import java.util.List;

/**
 * The root's reaction of an {@link AndroidLibrary} project. It applies the {@code com.android.library} plugin of the
 * Android Gradle Plugin, and configures the properties of the {@code androidLibrary} block. The trait reaction
 * {@link AndroidSoftwareReaction} configures the properties of {@link AndroidSoftware} when this reaction applies the
 * plugin.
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
