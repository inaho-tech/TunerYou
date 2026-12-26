package app.hush.music.data.library

import app.hush.music.core.database.HushDao
import app.hush.music.core.database.SearchHistoryEntity
import app.hush.music.core.database.toEntity
import app.hush.music.core.database.toModel
import app.hush.music.core.database.PlaylistEntity
import app.hush.music.core.database.PlaylistTrackEntity
import app.hush.music.core.database.ArtistCatalogCacheEntity
import app.hush.music.core.model.Playlist
import app.hush.music.core.model.Track
import app.hush.music.core.model.Artist
import app.hush.music.core.database.toArtistCatalogEntity
import kotlinx.coroutines.flow.map

class LibraryRepository(private val dao: HushDao) {
    val favorites = dao.favorites().map { list -> list.map { it.toModel() } }
    val recent = dao.recent().map { list -> list.map { it.toModel() } }
    val mostPlayed = dao.mostPlayed().map { list -> list.map { it.toModel() } }
    val searchHistory = dao.searchHistory()
    val playlists = dao.playlists().map { entries -> entries.map { Playlist(it.id, it.name, it.createdAt) } }
    val followedArtists = dao.followedArtists().map { entries -> entries.map { it.toModel() } }

    suspend fun rememberSearch(query: String) =
        dao.addSearch(SearchHistoryEntity(query.trim(), System.currentTimeMillis()))

    suspend fun rememberTrack(track: Track) {
        dao.upsert(track.toEntity(dao.track(track.id)))
    }

    suspend fun markPlayed(track: Track) {
        rememberTrack(track)
        dao.markPlayed(track.id, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(track: Track) {
        rememberTrack(track)
        dao.toggleFavorite(track.id)
    }

    fun playlistTracks(playlistId: Long) = dao.playlistTracks(playlistId).map { tracks -> tracks.map { it.toModel() } }
    fun playlistsContaining(trackId: String) = dao.playlistsContaining(trackId).map { entries ->
        entries.map { Playlist(it.id, it.name, it.createdAt) }
    }

    suspend fun createPlaylist(name: String): Long = dao.createPlaylist(
        PlaylistEntity(name = name.trim().ifBlank { "新しいプレイリスト" }, createdAt = System.currentTimeMillis()),
    )

    suspend fun deletePlaylist(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun addToPlaylist(playlistId: Long, track: Track) {
        rememberTrack(track)
        dao.addPlaylistTrack(
            PlaylistTrackEntity(playlistId, track.id, dao.nextPlaylistPosition(playlistId), System.currentTimeMillis()),
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: String) = dao.removePlaylistTrack(playlistId, trackId)

    suspend fun toggleFollow(artist: Artist) {
        val existing = dao.followedArtist(artist.id) ?: dao.followedArtistByName(artist.name)
        if (existing == null) dao.followArtist(artist.toEntity())
        else dao.unfollowArtist(existing.id)
    }

    suspend fun refreshFollowedArtist(artist: Artist) {
        val existing = dao.followedArtist(artist.id) ?: dao.followedArtistByName(artist.name) ?: return
        if (existing.id != artist.id) dao.unfollowArtist(existing.id)
        dao.followArtist(artist.toEntity(existing.followedAt))
    }

    suspend fun cachedArtistTracks(artistId: String): List<Track> {
        val tracks = dao.artistCatalogTracks(artistId).map { it.toModel() }
        if (tracks.isNotEmpty()) dao.touchArtistCatalog(artistId, System.currentTimeMillis())
        return tracks
    }

    suspend fun cacheArtistTracks(artistId: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.replaceArtistCatalog(
            cache = ArtistCatalogCacheEntity(artistId, cachedAt = now, lastAccessedAt = now),
            tracks = tracks.mapIndexed { index, track -> track.toArtistCatalogEntity(artistId, index) },
            cacheLimit = MAX_ARTIST_CATALOGS,
        )
    }

    private companion object {
        const val MAX_ARTIST_CATALOGS = 12
    }
}
