package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_thumbnails")
data class SavedThumbnail(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val sareeOutfit: String,
    val manOutfit: String,
    val backgroundStyle: String,
    val mood: String,
    val compiledPrompt: String,
    val nepaliCta: String = "",
    val englishCta: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ThumbnailDao {
    @Query("SELECT * FROM saved_thumbnails ORDER BY timestamp DESC")
    fun getAllSaved(): Flow<List<SavedThumbnail>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(thumbnail: SavedThumbnail)

    @Delete
    suspend fun delete(thumbnail: SavedThumbnail)
}

@Entity(tableName = "social_accounts")
data class SocialAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val platform: String, // "YouTube", "Facebook", "TikTok", "Instagram"
    val handle: String,   // "@UdayaTech"
    val profileUrl: String, // "https://youtube.com/c/UdayaTech"
    val followers: Long = 0L,
    val likes: Long = 0L,
    val views: Long = 0L,
    val postsCount: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Dao
interface SocialAccountDao {
    @Query("SELECT * FROM social_accounts ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<SocialAccount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: SocialAccount)

    @Update
    suspend fun update(account: SocialAccount)

    @Delete
    suspend fun delete(account: SocialAccount)
}

@Entity(tableName = "user_accounts")
data class UserAccount(
    @PrimaryKey val email: String,
    val passwordPlain: String,
    val fullName: String = "",
    val lastLogin: Long = System.currentTimeMillis()
)

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)
}

@Database(entities = [SavedThumbnail::class, SocialAccount::class, UserAccount::class], version = 3, exportSchema = false)
abstract class ThumbnailDatabase : RoomDatabase() {
    abstract fun thumbnailDao(): ThumbnailDao
    abstract fun socialAccountDao(): SocialAccountDao
    abstract fun userAccountDao(): UserAccountDao

    companion object {
        @Volatile
        private var INSTANCE: ThumbnailDatabase? = null

        fun getDatabase(context: Context): ThumbnailDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ThumbnailDatabase::class.java,
                    "thumbnail_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
