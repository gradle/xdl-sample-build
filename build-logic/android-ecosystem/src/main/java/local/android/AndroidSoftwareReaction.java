package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;
import local.common.PluginSupport;

/**
 * Shared wiring for every android component. Applies no plugin itself: the
 * wiring waits until the root's reaction applies an AGP plugin, all of which
 * apply com.android.base underneath.
 */
public class AndroidSoftwareReaction implements Reaction<AndroidSoftware, Project> {

    @Override
    public void on(AndroidSoftware data, Project context, ReactionScope scope) {
        PluginSupport.whenPluginApplied(context, "com.android.base", "AndroidSoftware", () ->
                AndroidSupport.linkAndroidSoftware(context, data, AndroidSupport.androidExtension(context)));
    }
}
