package app.hush.music.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import app.hush.music.core.model.Track
import app.hush.music.core.model.Artist

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val url: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val isFavorite: Boolean,
    val lastPlayedAt: Long,
    val playCount: Int,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val query: String, val searchedAt: Long)

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val trackId: String,
    val syncedLyrics: String?,
    val plainLyrics: String?,
    val source: String,
    val cachedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(entity = PlaylistEntity::class, parentColumns = ["id"], childColumns = ["playlistId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TrackEntity::class, parentColumns = ["id"], childColumns = ["trackId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("playlistId"), Index("trackId")],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val position: Int,
    val addedAt: Long,
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val thumbnailUrl: String?,
    val subscriberCount: Long?,
    val verified: Boolean,
    val followedAt: Long,
)

@Entity(tableName = "artist_catalog_cache")
data class ArtistCatalogCacheEntity(
    @PrimaryKey val artistId: String,
    val cachedAt: Long,
    val lastAccessedAt: Long,
)

@Entity(
    tableName = "artist_catalog_tracks",
    primaryKeys = ["artistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = ArtistCatalogCacheEntity::class,
            parentColumns = ["artistId"],
            childColumns = ["artistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("artistId")],
)
data class ArtistCatalogTrackEntity(
    val artistId: String,
    val trackId: String,
    val position: Int,
    val title: String,
    val artist: String,
    val url: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val isLive: Boolean,
    val source: String,
)

@Entity(tableName = "offline_tracks")
data class OfflineTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val isLive: Boolean,
    val source: String,
    val localPath: String,
    val mimeType: String?,
    val fileSize: Long,
    val downloadedAt: Long,
    val downloadStatus: String = "complete",
    val downloadProgress: Int = 100,
    val downloadError: String? = null,
)

fun TrackEntity.toModel() = Track(id, title, artist, url, thumbnailUrl, durationSeconds)
fun Track.toEntity(previous: TrackEntity? = null) = TrackEntity(
    id, title, artist, url, thumbnailUrl, durationSeconds,
    previous?.isFavorite ?: false,
    previous?.lastPlayedAt ?: 0,
    previous?.playCount ?: 0,
)

fun FollowedArtistEntity.toModel() = Artist(id, name, url, thumbnailUrl, subscriberCount, verified)
fun Artist.toEntity(followedAt: Long = System.currentTimeMillis()) = FollowedArtistEntity(
    id, name, url, thumbnailUrl, subscriberCount, verified, followedAt,
)

fun ArtistCatalogTrackEntity.toModel() = Track(
    trackId, title, artist, url, thumbnailUrl, durationSeconds, isLive, source,
)

fun Track.toArtistCatalogEntity(artistId: String, position: Int) = ArtistCatalogTrackEntity(
    artistId, id, position, title, artist, url, thumbnailUrl, durationSeconds, isLive, source,
)

fun OfflineTrackEntity.toTrackModel() = Track(
    trackId, title, artist, sourceUrl, thumbnailUrl, durationSeconds, isLive, source,
)

fun Track.toOfflineEntity(
    localPath: String,
    mimeType: String?,
    fileSize: Long,
    downloadedAt: Long = System.currentTimeMillis(),
    downloadStatus: String = "complete",
    downloadProgress: Int = 100,
    downloadError: String? = null,
) = OfflineTrackEntity(
    id, title, artist, url, thumbnailUrl, durationSeconds, isLive, source,
    localPath, mimeType, fileSize, downloadedAt, downloadStatus, downloadProgress, downloadError,
)
