package org.gradle.experimental.android;

import org.gradle.api.Project;
import org.gradle.api.xdcl.Reaction;
import org.gradle.api.xdcl.ReactionScope;

/**
 * Reacts to the {@code room} extension on an android component: applies the room
 * and KSP plugins, kotlin codegen, the schema directory, and the dependencies.
 */
public class RoomReaction implements Reaction<Room, Project> {

    static final String DEFAULT_ROOM_VERSION = "2.8.4";

    @Override
    public void on(Room data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("androidx.room");
        context.getPluginManager().apply("com.google.devtools.ksp");

        context.getExtensions().getByType(com.google.devtools.ksp.gradle.KspExtension.class)
                .arg("room.generateKotlin", "true");

        androidx.room.gradle.RoomExtension roomExtension =
                context.getExtensions().getByType(androidx.room.gradle.RoomExtension.class);
        String schemaDirectory = data.schemaDirectory().getOrNull();
        if (schemaDirectory != null) {
            roomExtension.schemaDirectory(schemaDirectory);
        }

        String version = data.version().getOrElse(DEFAULT_ROOM_VERSION);
        context.getDependencies().add("implementation", "androidx.room:room-runtime:" + version);
        context.getDependencies().add("implementation", "androidx.room:room-ktx:" + version);
        context.getDependencies().add("ksp", "androidx.room:room-compiler:" + version);
    }
}
