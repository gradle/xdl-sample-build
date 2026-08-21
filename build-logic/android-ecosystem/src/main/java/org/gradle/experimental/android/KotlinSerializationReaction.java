package org.gradle.experimental.android;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Reacts to the {@code kotlinSerialization} extension on an android component:
 * applies the serialization compiler plugin (works under built-in Kotlin) and
 * optionally adds the JSON runtime.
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
