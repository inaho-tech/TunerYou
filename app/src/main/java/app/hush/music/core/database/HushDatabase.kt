package app.hush.music.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class, SearchHistoryEntity::class, LyricsCacheEntity::class, PlaylistEntity::class, PlaylistTrackEntity::class, FollowedArtistEntity::class, ArtistCatalogCacheEntity::class, ArtistCatalogTrackEntity::class, OfflineTrackEntity::class],
    version = 10,
    exportSchema = false,
)
abstract class HushDatabase : RoomDatabase() {
    abstract fun dao(): HushDao
}
