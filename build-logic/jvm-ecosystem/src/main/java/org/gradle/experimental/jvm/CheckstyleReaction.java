package org.gradle.experimental.jvm;

import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.plugins.quality.CheckstylePlugin;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Reacts to the {@code checkstyle} extension on any JVM component: applies the real
 * checkstyle plugin and maps the declared conventions onto its extension.
 */
public class CheckstyleReaction implements Reaction<Checkstyle, Project> {

    @Override
    public void on(Checkstyle data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("checkstyle");

        CheckstyleExtension checkstyle = context.getExtensions().getByType(CheckstyleExtension.class);
        checkstyle.setToolVersion(
                data.checkstyleVersion().getOrElse(CheckstylePlugin.DEFAULT_CHECKSTYLE_VERSION));

        Directory settingsDirectory = context.getLayout().getSettingsDirectory();
        Directory configDirectory = settingsDirectory.dir(data.configDirectory().getOrElse("config"));
        checkstyle.getConfigDirectory().set(configDirectory);
        checkstyle.setConfigFile(data.configFile()
                .map(path -> settingsDirectory.file(path).getAsFile())
                .getOrElse(configDirectory.file("checkstyle.xml").getAsFile()));
    }
}
