package app.grapheneos.camera.data.core.store

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.data.media.store.MediaPrefs
import app.grapheneos.camera.data.media.store.MediaPrefsMigration
import app.grapheneos.camera.data.media.store.StoragePrefs
import app.grapheneos.camera.data.media.store.StoragePrefsMigration
import app.grapheneos.camera.data.settings.store.SettingsPrefs
import app.grapheneos.camera.data.settings.store.SettingsPrefsMigration
import app.grapheneos.camera.testutil.LEGACY_CAPTURE_KEY_NAMES
import app.grapheneos.camera.testutil.LEGACY_COMMON_ENTRIES
import app.grapheneos.camera.testutil.LEGACY_MODE_FILE_NAMES
import app.grapheneos.camera.testutil.LEGACY_STORAGE_KEY_NAMES
import app.grapheneos.camera.testutil.clearLegacyPreferences
import app.grapheneos.camera.testutil.legacyCommonsFile
import app.grapheneos.camera.testutil.legacyCommonsFileExists
import app.grapheneos.camera.testutil.legacyModeFileExists
import app.grapheneos.camera.testutil.preferenceFilesOf
import app.grapheneos.camera.testutil.writeLegacyPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LegacyMigrationOwnershipTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val files = preferenceFilesOf(context)

    private val settings = SettingsPrefsMigration(files)
    private val storage = StoragePrefsMigration(files)
    private val media = MediaPrefsMigration(files)

    @Before
    fun clearLegacyFiles() {
        clearLegacyPreferences(context)
    }

    @Test
    fun migrations_inAnyOrder_produceTheSameResultAndLeaveNoLegacyFile() {
        runTest {
            val migrated = ORDERS.map { order -> migrateIn(order) }

            migrated.forEach { assertEquals(migrated.first(), it) }
        }
    }

    @Test
    fun legacyKeyOwnership_isDisjointAndComplete() {
        runTest {
            val settingsOwned = keysRemovedBy { settings.cleanUp() }
            val storageOwned = keysRemovedBy { storage.cleanUp() }
            val mediaOwned = keysRemovedBy { media.cleanUp() }

            assertEquals(emptySet<String>(), settingsOwned.intersect(storageOwned))
            assertEquals(emptySet<String>(), settingsOwned.intersect(mediaOwned))
            assertEquals(emptySet<String>(), storageOwned.intersect(mediaOwned))
            assertEquals(LEGACY_COMMON_ENTRIES.keys, settingsOwned + storageOwned + mediaOwned)
            assertEquals(LEGACY_STORAGE_KEY_NAMES, storageOwned)
            assertEquals(LEGACY_CAPTURE_KEY_NAMES, mediaOwned)
        }
    }

    @Test
    fun cleanUp_lastOwnerToRun_deletesTheCommonsFile() {
        runTest {
            writeLegacyPreferences(context)

            media.cleanUp()

            assertTrue("two owners have still to read", legacyCommonsFileExists(context))

            storage.cleanUp()

            assertTrue("the settings have still to be read", legacyCommonsFileExists(context))

            settings.cleanUp()

            assertFalse(legacyCommonsFileExists(context))
        }
    }

    private suspend fun migrateIn(order: List<Owner>): Migrated {
        clearLegacyPreferences(context)
        writeLegacyPreferences(context)

        val migrated = order.fold(Migrated()) { carried, owner -> migrate(owner, carried) }

        assertNoLegacyFileLeft(order.joinToString())

        return migrated
    }

    private suspend fun migrate(owner: Owner, into: Migrated): Migrated {
        return when (owner) {
            Owner.SETTINGS -> into.copy(settings = carryOver(settings, SettingsPrefs()))
            Owner.STORAGE -> into.copy(storage = carryOver(storage, StoragePrefs()))
            Owner.MEDIA -> into.copy(media = carryOver(media, MediaPrefs()))
        }
    }

    private suspend fun <T> carryOver(migration: DataMigration<T>, freshInstall: T): T {
        assertTrue("nothing to migrate", migration.shouldMigrate(freshInstall))

        val migrated = migration.migrate(freshInstall)
        migration.cleanUp()
        return migrated
    }

    private suspend fun keysRemovedBy(cleanUp: suspend () -> Unit): Set<String> {
        clearLegacyPreferences(context)
        writeLegacyPreferences(context)

        val before = legacyCommonsFile(context).all.keys.toSet()
        cleanUp()

        return before - legacyCommonsFile(context).all.keys
    }

    private fun assertNoLegacyFileLeft(order: String) {
        assertFalse(order, legacyCommonsFileExists(context))

        LEGACY_MODE_FILE_NAMES.forEach { name ->
            assertFalse("$order, $name", legacyModeFileExists(context, name))
        }
    }

    private enum class Owner {
        SETTINGS,
        STORAGE,
        MEDIA,
    }

    private data class Migrated(
        val settings: SettingsPrefs? = null,
        val storage: StoragePrefs? = null,
        val media: MediaPrefs? = null,
    )

    private companion object {
        val ORDERS = listOf(
            listOf(Owner.SETTINGS, Owner.STORAGE, Owner.MEDIA),
            listOf(Owner.SETTINGS, Owner.MEDIA, Owner.STORAGE),
            listOf(Owner.STORAGE, Owner.SETTINGS, Owner.MEDIA),
            listOf(Owner.STORAGE, Owner.MEDIA, Owner.SETTINGS),
            listOf(Owner.MEDIA, Owner.SETTINGS, Owner.STORAGE),
            listOf(Owner.MEDIA, Owner.STORAGE, Owner.SETTINGS),
        )
    }
}
