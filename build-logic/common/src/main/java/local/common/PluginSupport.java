package local.common;

import org.gradle.api.GradleException;
import org.gradle.api.Project;

/**
 * The helper with which a trait reaction waits for the plugin of the root's reaction. The root's reaction is the
 * reaction bound to the root type of a project.
 */
public final class PluginSupport {

    private PluginSupport() {
    }

    /**
     * Runs {@code action} when the plugin {@code pluginId} is applied to {@code project}. A trait reaction calls it
     * with the work that configures the plugin of the root's reaction.
     *
     * <p>At one node, the trait reactions run before the root's reaction, and the extension reactions run after it.
     * When a trait reaction runs, the root's reaction has not applied its plugin yet.
     *
     * <p>When no reaction applies the plugin, the project fails after its evaluation. The failure message names
     * {@code facadeName} as the trait that requires the plugin.
     *
     * <p>Deliberate: a trait reaction applies no plugin, so that only the root's reaction picks the plugins of a
     * project. The roots that carry one trait can apply different plugins, such as {@code com.android.application}
     * and {@code com.android.library}.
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
