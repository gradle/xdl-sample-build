package local.android;

import org.junit.jupiter.api.Test;

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The setup of Room in a project that activates {@code room}, with a schema directory. See {@code RoomReaction}.
 */
class AndroidRoomIntegTest extends AbstractAndroidEcosystemTest {

    @Test
    void room_entity_and_dao_compile_and_the_schema_directory_is_honored() {
        // given
        writeAndroidDefaultSettings("lib");
        file("lib/build.gradle.xdl", """
            androidLibrary {
              namespace "org.example.lib"
              compileSdk 36
              room {
                schemaDirectory "schemas"
              }
            }
            """);
        file("lib/src/main/kotlin/org/example/lib/Note.kt", """
            package org.example.lib

            import androidx.room.Dao
            import androidx.room.Database
            import androidx.room.Entity
            import androidx.room.Insert
            import androidx.room.PrimaryKey
            import androidx.room.Query
            import androidx.room.RoomDatabase

            @Entity
            data class Note(
                @PrimaryKey(autoGenerate = true) val id: Long = 0,
                val text: String
            )

            @Dao
            interface NoteDao {
                @Insert
                fun insert(note: Note): Long

                @Query("SELECT * FROM Note")
                fun all(): List<Note>
            }

            @Database(entities = [Note::class], version = 1)
            abstract class NotesDatabase : RoomDatabase() {
                abstract fun notes(): NoteDao
            }
            """);

        // when
        var result = succeeds(":lib:compileDebugKotlin");

        // then
        assertTaskOutcome(result, ":lib:compileDebugKotlin", SUCCESS);
        // The Room compiler generated this class, through Kotlin Symbol Processing.
        assertNotNull(findClassFile("lib", "NotesDatabase_Impl"));

        // and
        assertFalse(filesIn("lib/schemas").isEmpty(), "Room schemas in lib/schemas");
    }
}
