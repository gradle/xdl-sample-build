package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The extension reaction of {@link Hilt}. It applies Kotlin Symbol Processing (KSP) and the Hilt Gradle plugin, and
 * adds the Hilt runtime and compiler.
 */
public class HiltReaction implements Reaction<Hilt, Project> {

    static final String HILT_VERSION = "2.60.1";

    @Override
    public void on(Hilt data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("com.google.devtools.ksp");
        context.getDependencies().add("ksp", "com.google.dagger:hilt-android-compiler:" + HILT_VERSION);
        context.getPluginManager().apply("dagger.hilt.android.plugin");
        context.getExtensions().getByType(dagger.hilt.android.plugin.HiltExtension.class)
                .setEnableAggregatingTask(data.enableAggregatingTask().get());
        context.getDependencies().add("implementation", "com.google.dagger:hilt-android:" + HILT_VERSION);
        context.getDependencies().add("kspTest", "com.google.dagger:hilt-android-compiler:" + HILT_VERSION);
    }
}
