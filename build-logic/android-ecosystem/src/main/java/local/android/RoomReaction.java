package local.android;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The extension reaction of {@link Room}. It applies the Room plugin and Kotlin Symbol Processing (KSP), makes Room
 * generate Kotlin, and adds the Room runtime, KTX and compiler.
 */
public class RoomReaction implements Reaction<Room, Project> {

    static final String DEFAULT_ROOM_VERSION = "2.8.5";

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
