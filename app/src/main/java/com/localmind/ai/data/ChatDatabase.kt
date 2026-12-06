package com.localmind.ai.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "conversations") data class Conversation(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val createdAt: Long = System.currentTimeMillis(), val updatedAt: Long = System.currentTimeMillis())
@Entity(tableName = "messages", foreignKeys = [ForeignKey(entity = Conversation::class, parentColumns = ["id"], childColumns = ["conversationId"], onDelete = ForeignKey.CASCADE)], indices = [Index("conversationId")]) data class StoredMessage(@PrimaryKey(autoGenerate = true) val id: Long = 0, val conversationId: Long, val role: String, val text: String, val createdAt: Long = System.currentTimeMillis())
@Dao interface ChatDao {
  @Query("SELECT * FROM conversations ORDER BY updatedAt DESC") fun conversations(): Flow<List<Conversation>>
  @Query("SELECT * FROM messages WHERE conversationId=:id ORDER BY id") fun messages(id: Long): Flow<List<StoredMessage>>
  @Insert suspend fun insert(c: Conversation): Long
  @Insert suspend fun insert(m: StoredMessage): Long
  @Query("UPDATE conversations SET updatedAt=:time WHERE id=:id") suspend fun touch(id: Long, time: Long = System.currentTimeMillis())
  @Query("DELETE FROM messages WHERE conversationId=:conversationId AND role='assistant' AND id=(SELECT MAX(id) FROM messages WHERE conversationId=:conversationId AND role='assistant')") suspend fun deleteLastAssistant(conversationId: Long)
}
@Database(entities = [Conversation::class, StoredMessage::class], version = 1) abstract class ChatDatabase : RoomDatabase() { abstract fun dao(): ChatDao
 companion object { fun create(context: Context) = Room.databaseBuilder(context, ChatDatabase::class.java, "localmind.db").fallbackToDestructiveMigration().build() }
}

