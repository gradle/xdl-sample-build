package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The extension reaction of {@link KotlinSerialization}. It applies the Kotlin serialization compiler plugin, and
 * adds the JSON runtime when {@code jsonEnabled} is true.
 */
public class KotlinSerializationReaction implements Reaction<KotlinSerialization, Project> {

    static final String DEFAULT_SERIALIZATION_VERSION = "1.9.0";

    @Override
    public void on(KotlinSerialization data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("org.jetbrains.kotlin.plugin.serialization");
        if (data.jsonEnabled().getOrElse(false)) {
            context.getDependencies().add("implementation",
                    "org.jetbrains.kotlinx:kotlinx-serialization-json:"
                            + data.version().getOrElse(DEFAULT_SERIALIZATION_VERSION));
        }
    }
}
