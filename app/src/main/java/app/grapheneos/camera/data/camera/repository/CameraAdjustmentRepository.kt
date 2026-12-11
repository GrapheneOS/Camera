package app.grapheneos.camera.data.camera.repository

import androidx.camera.core.CameraInfo
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.datastore.core.DataStore
import app.grapheneos.camera.data.camera.mapper.CameraAdjustmentsMapper
import app.grapheneos.camera.data.camera.model.CameraAdjustments
import app.grapheneos.camera.data.camera.session.CameraAdjustmentSupport
import app.grapheneos.camera.data.camera.store.CameraAdjustmentPrefs
import app.grapheneos.camera.data.core.model.ModeSlot
import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.DefaultDispatcher
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

interface CameraAdjustmentRepository {

    val adjustments: StateFlow<CameraAdjustments>

    fun probe(provider: ProcessCameraProvider)

    fun record(
        slot: ModeSlot,
        cameraInfo: CameraInfo,
    )
}

internal class CameraAdjustmentRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<CameraAdjustmentPrefs>,
    private val cameraAdjustmentsMapper: CameraAdjustmentsMapper,
    private val cameraAdjustmentSupport: CameraAdjustmentSupport,
    @ApplicationScope private val writeScope: CoroutineScope,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : CameraAdjustmentRepository {

    private val _adjustments = MutableStateFlow(
        cameraAdjustmentsMapper.map(runBlocking { dataStore.data.first() }),
    )
    override val adjustments: StateFlow<CameraAdjustments> = _adjustments.asStateFlow()

    override fun probe(provider: ProcessCameraProvider) {
        val byLens = cameraAdjustmentSupport.adjustmentsByLens(provider)

        update { adjustments -> adjustments.copy(byLens = byLens) }
    }

    override fun record(
        slot: ModeSlot,
        cameraInfo: CameraInfo,
    ) {
        val offered = cameraAdjustmentSupport.adjustments(cameraInfo)

        update { adjustments ->
            adjustments.withCamera(
                slot = slot,
                adjustments = offered,
            )
        }
    }

    private fun update(transform: (CameraAdjustments) -> CameraAdjustments) {
        val previous = _adjustments.value
        val updated = transform(previous)

        if (updated == previous) return

        _adjustments.value = updated
        writeScope.launch(defaultDispatcher) {
            dataStore.updateData { cameraAdjustmentsMapper.map(_adjustments.value) }
        }
    }
}
