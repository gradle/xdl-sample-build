package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.PluginSupport;

/**
 * The trait reaction of {@link AndroidSoftware}, which configures the {@code android} extension of the Android Gradle
 * Plugin (AGP) from the properties of the trait. It waits for the {@code com.android.base} plugin; see
 * {@link PluginSupport#whenPluginApplied}. The {@code com.android.application} and {@code com.android.library}
 * plugins of AGP apply {@code com.android.base}.
 */
public class AndroidSoftwareReaction implements Reaction<AndroidSoftware, Project> {

    @Override
    public void on(AndroidSoftware data, Project context, ReactionScope scope) {
        PluginSupport.whenPluginApplied(context, "com.android.base", "AndroidSoftware", () ->
                AndroidSupport.linkAndroidSoftware(context, data, AndroidSupport.androidExtension(context)));
    }
}
