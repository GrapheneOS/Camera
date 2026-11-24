package app.grapheneos.camera.data.camera.repository

import androidx.camera.core.CameraInfo
import androidx.camera.lifecycle.ProcessCameraProvider
import app.grapheneos.camera.data.camera.mapper.CameraAdjustmentsMapperImpl
import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.model.LensAdjustments
import app.grapheneos.camera.data.camera.session.CameraAdjustmentSupport
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.camera.store.StoredCameraAdjustments
import app.grapheneos.camera.data.camera.store.StoredLensAdjustments
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.data.core.store.InMemoryDataStore
import app.grapheneos.camera.testutil.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CameraAdjustmentRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataStore = InMemoryDataStore(
        CameraAdjustmentPrefs(
            lenses = StoredCameraAdjustments(
                back = StoredLensAdjustments(isExposureAdjustable = true),
            ),
        ),
    )
    private val cameraAdjustmentSupport = mockk<CameraAdjustmentSupport>()
    private val cameraInfo = mockk<CameraInfo>()
    private val stored = CameraAdjustments(byLens = mapOf(LensFacing.BACK to ADJUSTABLE))
    private val night = ModeSlot(
        mode = CameraMode.NIGHT,
        lensFacing = LensFacing.BACK,
    )

    @Test
    fun whatWasStored_isThereBeforeAnyCameraIsRead() {
        runTest {
            assertEquals(stored, repository().adjustments.value)
        }
    }

    @Test
    fun probe_readsEveryLensAndKeepsWhatExtensionModesReported() {
        runTest {
            val provider = mockk<ProcessCameraProvider>()
            every { cameraAdjustmentSupport.adjustmentsByLens(provider) } returns mapOf(
                LensFacing.BACK to LensAdjustments(),
                LensFacing.FRONT to ADJUSTABLE,
            )
            every { cameraAdjustmentSupport.adjustments(cameraInfo) } returns LensAdjustments()
            val repository = repository()
            repository.record(
                slot = night,
                cameraInfo = cameraInfo,
            )

            repository.probe(provider)

            assertEquals(
                CameraAdjustments(
                    byLens = mapOf(
                        LensFacing.BACK to LensAdjustments(),
                        LensFacing.FRONT to ADJUSTABLE,
                    ),
                    byExtensionMode = mapOf(night to LensAdjustments()),
                ),
                repository.adjustments.value,
            )
        }
    }

    @Test
    fun aBoundCamerasReport_isSavedForTheNextLaunch() {
        runTest {
            every { cameraAdjustmentSupport.adjustments(cameraInfo) } returns LensAdjustments()

            repository().record(
                slot = night,
                cameraInfo = cameraInfo,
            )

            assertEquals(
                stored.withCamera(
                    slot = night,
                    adjustments = LensAdjustments(),
                ),
                repository().adjustments.value,
            )
        }
    }

    @Test
    fun anUnchangedReport_leavesTheFileAlone() {
        runTest {
            every { cameraAdjustmentSupport.adjustments(cameraInfo) } returns ADJUSTABLE
            val before = dataStore.data.first()

            repository().record(
                slot = ModeSlot(
                    mode = CameraMode.CAMERA,
                    lensFacing = LensFacing.BACK,
                ),
                cameraInfo = cameraInfo,
            )

            assertEquals(before, dataStore.data.first())
        }
    }

    private fun TestScope.repository(): CameraAdjustmentRepository {
        return CameraAdjustmentRepositoryImpl(
            dataStore = dataStore,
            cameraAdjustmentsMapper = CameraAdjustmentsMapperImpl(),
            cameraAdjustmentSupport = cameraAdjustmentSupport,
            writeScope = backgroundScope,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
        )
    }

    private companion object {
        private val ADJUSTABLE = LensAdjustments(isExposureAdjustable = true)
    }
}
