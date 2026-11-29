package local.common;

import org.gradle.api.GradleException;
import org.gradle.api.Project;

/**
 * Shared plugin handling for the non-root reactions of every ecosystem, hosted in
 * :common so every ecosystem plugin can use it.
 */
public final class PluginSupport {

    private PluginSupport() {
    }

    /**
     * Runs {@code action} once the root's reaction applies {@code pluginId}. A non-root
     * reaction applies no plugin itself, and it runs before the root's reaction, so it
     * waits for the plugin. When no reaction applies the plugin, the configuration of
     * the project fails once the project is evaluated.
     */
    public static void whenPluginApplied(Project project, String pluginId, String facadeName, Runnable action) {
        project.getPluginManager().withPlugin(pluginId, plugin -> action.run());
        project.afterEvaluate(evaluated -> requirePlugin(evaluated, pluginId, facadeName));
    }

    private static void requirePlugin(Project project, String pluginId, String facadeName) {
        if (!project.getPluginManager().hasPlugin(pluginId)) {
            throw new GradleException(
                    "'" + facadeName + "' requires the '" + pluginId + "' plugin on project '"
                            + project.getPath() + "', but it has not been applied. "
                            + "Applying it is the responsibility of the component's root reaction.");
        }
    }
}
