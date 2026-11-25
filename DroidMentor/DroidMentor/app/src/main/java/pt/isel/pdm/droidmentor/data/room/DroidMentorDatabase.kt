package pt.isel.pdm.droidmentor.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DroidMentorDatabase : RoomDatabase() {

    abstract fun conversationDao(): ConversationDao

    abstract fun messageDao(): MessageDao

    companion object {
        private const val DATABASE_NAME = "droidmentor.db"

        /** Database stored on the device (used by the app). */
        fun create(context: Context): DroidMentorDatabase =
            Room.databaseBuilder(context, DroidMentorDatabase::class.java, DATABASE_NAME).build()

        /** Database kept only in memory (used by tests). */
        fun createInMemory(context: Context): DroidMentorDatabase =
            Room.inMemoryDatabaseBuilder(context, DroidMentorDatabase::class.java).build()
    }
}
