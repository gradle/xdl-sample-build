package org.gradle.experimental.android;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;
import org.gradle.experimental.common.JvmSupport;

/**
 * Shared wiring for every android component. Applies no plugin itself — the
 * template's reaction must already have applied an AGP plugin, all of which
 * apply com.android.base underneath.
 */
public class AndroidSoftwareReaction implements Reaction<AndroidSoftware, Project> {

    @Override
    public void on(AndroidSoftware data, Project context, ReactionScope scope) {
        JvmSupport.requirePlugin(context, "com.android.base", "AndroidSoftware");
        AndroidSupport.linkAndroidSoftware(context, data, AndroidSupport.androidExtension(context));
    }
}
