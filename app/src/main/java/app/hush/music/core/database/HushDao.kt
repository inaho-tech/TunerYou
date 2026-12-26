package app.hush.music.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HushDao {
    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE")
    fun favorites(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun recent(limit: Int = 30): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit")
    fun mostPlayed(limit: Int = 30): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun track(id: String): TrackEntity?

    // REPLACE performs DELETE + INSERT in SQLite. That deletion cascades into
    // playlist_tracks, so merely playing or favoriting a track used to remove
    // it from every playlist. Room's UPSERT updates the existing parent row.
    @Upsert
    suspend fun upsert(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    @Query("UPDATE tracks SET lastPlayedAt = :now, playCount = playCount + 1 WHERE id = :id")
    suspend fun markPlayed(id: String, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSearch(entry: SearchHistoryEntity)

    @Query("SELECT query FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun searchHistory(): Flow<List<String>>

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM lyrics_cache WHERE trackId = :trackId LIMIT 1")
    suspend fun lyrics(trackId: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheLyrics(lyrics: LyricsCacheEntity)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun playlists(): Flow<List<PlaylistEntity>>

    @Insert
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPlaylistTrack(entry: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removePlaylistTrack(playlistId: Long, trackId: String)

    @Query("SELECT tracks.* FROM tracks INNER JOIN playlist_tracks ON tracks.id = playlist_tracks.trackId WHERE playlist_tracks.playlistId = :playlistId ORDER BY playlist_tracks.position")
    fun playlistTracks(playlistId: Long): Flow<List<TrackEntity>>

    @Query("SELECT playlists.* FROM playlists INNER JOIN playlist_tracks ON playlists.id = playlist_tracks.playlistId WHERE playlist_tracks.trackId = :trackId ORDER BY playlists.createdAt DESC")
    fun playlistsContaining(trackId: String): Flow<List<PlaylistEntity>>

    @Query("""
        SELECT followed_artists.* FROM followed_artists
        ORDER BY COALESCE((
            SELECT SUM(tracks.playCount) FROM tracks
            WHERE tracks.playCount > 0
                AND tracks.artist = followed_artists.name COLLATE NOCASE
        ), 0) DESC, followedAt DESC
    """)
    fun followedArtists(): Flow<List<FollowedArtistEntity>>

    @Query("SELECT * FROM followed_artists WHERE id = :artistId LIMIT 1")
    suspend fun followedArtist(artistId: String): FollowedArtistEntity?

    @Query("SELECT * FROM followed_artists WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun followedArtistByName(name: String): FollowedArtistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun followArtist(artist: FollowedArtistEntity)

    @Query("DELETE FROM followed_artists WHERE id = :artistId")
    suspend fun unfollowArtist(artistId: String)

    @Query("SELECT * FROM artist_catalog_tracks WHERE artistId = :artistId ORDER BY position")
    suspend fun artistCatalogTracks(artistId: String): List<ArtistCatalogTrackEntity>

    @Query("UPDATE artist_catalog_cache SET lastAccessedAt = :accessedAt WHERE artistId = :artistId")
    suspend fun touchArtistCatalog(artistId: String, accessedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtistCatalog(cache: ArtistCatalogCacheEntity)

    @Query("DELETE FROM artist_catalog_tracks WHERE artistId = :artistId")
    suspend fun deleteArtistCatalogTracks(artistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtistCatalogTracks(tracks: List<ArtistCatalogTrackEntity>)

    @Query("DELETE FROM artist_catalog_cache WHERE artistId NOT IN (SELECT artistId FROM artist_catalog_cache ORDER BY lastAccessedAt DESC LIMIT :limit)")
    suspend fun trimArtistCatalogCache(limit: Int)

    @Query("SELECT * FROM offline_tracks ORDER BY downloadedAt DESC")
    fun offlineTracks(): Flow<List<OfflineTrackEntity>>

    @Query("SELECT * FROM offline_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun offlineTrack(trackId: String): OfflineTrackEntity?

    @Upsert
    suspend fun upsertOfflineTrack(track: OfflineTrackEntity)

    @Query("UPDATE offline_tracks SET downloadStatus = :status, downloadProgress = :progress, downloadError = :error, fileSize = :fileSize WHERE trackId = :trackId")
    suspend fun updateOfflineDownload(
        trackId: String,
        status: String,
        progress: Int,
        error: String?,
        fileSize: Long,
    )

    @Query("DELETE FROM offline_tracks WHERE trackId = :trackId")
    suspend fun deleteOfflineTrack(trackId: String)

    @Transaction
    suspend fun replaceArtistCatalog(
        cache: ArtistCatalogCacheEntity,
        tracks: List<ArtistCatalogTrackEntity>,
        cacheLimit: Int,
    ) {
        upsertArtistCatalog(cache)
        deleteArtistCatalogTracks(cache.artistId)
        if (tracks.isNotEmpty()) insertArtistCatalogTracks(tracks)
        trimArtistCatalogCache(cacheLimit)
    }
}
