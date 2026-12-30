package app.hush.music

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.hush.music.core.database.HushDatabase
import app.hush.music.core.network.ExtractorDownloader
import app.hush.music.core.settings.UserSettings
import app.hush.music.data.extractor.MusicSearchRepository
import app.hush.music.data.library.LibraryRepository
import app.hush.music.data.lyrics.LyricsRepository
import app.hush.music.data.lyrics.MusicMetadataResolver
import app.hush.music.data.offline.NetworkMonitor
import app.hush.music.data.offline.OfflineRepository
import app.hush.music.playback.PlaybackConnection
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class HushApplication : Application() {
    // The session and the UI share one queue even when the activity is recreated.
    val playback by lazy { PlaybackConnection(this) }
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NewPipe.init(ExtractorDownloader(), Localization("ja", "JP"), ContentCountry("JP"))
        val database = Room.databaseBuilder(this, HushDatabase::class.java, "hush.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
            .build()
        container = AppContainer(
            search = MusicSearchRepository(),
            library = LibraryRepository(database.dao()),
            lyrics = LyricsRepository(database.dao(), MusicMetadataResolver()),
            offline = OfflineRepository(this, database.dao()),
            network = NetworkMonitor(this),
            settings = UserSettings(this),
        )
    }

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
            database.execSQL("CREATE TABLE IF NOT EXISTS `playlist_tracks` (`playlistId` INTEGER NOT NULL, `trackId` TEXT NOT NULL, `position` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `trackId`), FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`trackId`) REFERENCES `tracks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_playlistId` ON `playlist_tracks` (`playlistId`)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_tracks_trackId` ON `playlist_tracks` (`trackId`)")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `followed_artists` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL, `thumbnailUrl` TEXT, `subscriberCount` INTEGER, `verified` INTEGER NOT NULL, `followedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `artist_catalog_cache` (`artistId` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, PRIMARY KEY(`artistId`))")
            database.execSQL("CREATE TABLE IF NOT EXISTS `artist_catalog_tracks` (`artistId` TEXT NOT NULL, `trackId` TEXT NOT NULL, `position` INTEGER NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `url` TEXT NOT NULL, `thumbnailUrl` TEXT, `durationSeconds` INTEGER NOT NULL, `isLive` INTEGER NOT NULL, `source` TEXT NOT NULL, PRIMARY KEY(`artistId`, `trackId`), FOREIGN KEY(`artistId`) REFERENCES `artist_catalog_cache`(`artistId`) ON UPDATE NO ACTION ON DELETE CASCADE)")
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_artist_catalog_tracks_artistId` ON `artist_catalog_tracks` (`artistId`)")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Version 4 briefly cached MUSIC_VIDEOS results in artist catalogs.
            // Rebuild only this derived cache; user library data remains untouched.
            database.execSQL("DELETE FROM `artist_catalog_cache`")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Artist catalogs now combine the official and exact-match Topic channels.
            // Clear only derived metadata so each artist is rebuilt from every source.
            database.execSQL("DELETE FROM `artist_catalog_cache`")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Topic-channel aggregation was removed. Rebuild only derived artist data
            // so previously cached Topic tracks do not remain in the catalog.
            database.execSQL("DELETE FROM `artist_catalog_cache`")
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `offline_tracks` (`trackId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `sourceUrl` TEXT NOT NULL, `thumbnailUrl` TEXT, `durationSeconds` INTEGER NOT NULL, `isLive` INTEGER NOT NULL, `source` TEXT NOT NULL, `localPath` TEXT NOT NULL, `mimeType` TEXT, `fileSize` INTEGER NOT NULL, `downloadedAt` INTEGER NOT NULL, PRIMARY KEY(`trackId`))")
        }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE `offline_tracks` ADD COLUMN `downloadStatus` TEXT NOT NULL DEFAULT 'complete'")
            database.execSQL("ALTER TABLE `offline_tracks` ADD COLUMN `downloadProgress` INTEGER NOT NULL DEFAULT 100")
            database.execSQL("ALTER TABLE `offline_tracks` ADD COLUMN `downloadError` TEXT")
        }
    }

    private val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Older catalogs may start with whichever track was playing when opened.
            database.execSQL("DELETE FROM `artist_catalog_tracks`")
            database.execSQL("DELETE FROM `artist_catalog_cache`")
        }
    }
}

data class AppContainer(
    val search: MusicSearchRepository,
    val library: LibraryRepository,
    val lyrics: LyricsRepository,
    val offline: OfflineRepository,
    val network: NetworkMonitor,
    val settings: UserSettings,
)
