package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The extension reaction of {@link AndroidLint}. It applies the Android Lint plugin, {@code com.android.lint}, to a
 * library of JVM code.
 */
public class AndroidLintReaction implements Reaction<AndroidLint, Project> {

    @Override
    public void on(AndroidLint data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("com.android.lint");
    }
}
