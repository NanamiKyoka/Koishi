package com.nanami.koishi.feature.tools.lan_transfer

import android.content.Context
import android.content.ContextWrapper
import com.nanami.koishi.core.data.storage.FakeToolStorageDao
import com.nanami.koishi.feature.tools.lan_transfer.engine.discovery.DeviceDiscovery
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDevice
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDeviceProtocol
import com.nanami.koishi.feature.tools.lan_transfer.engine.model.LanDeviceType
import com.nanami.koishi.feature.tools.lan_transfer.engine.protocol.LocalDeviceInfoProvider
import com.nanami.koishi.feature.tools.lan_transfer.engine.protocol.LocalSendClient
import com.nanami.koishi.feature.tools.lan_transfer.engine.protocol.TransferFileDto
import com.nanami.koishi.feature.tools.lan_transfer.engine.security.LocalSendIdentityStore
import com.nanami.koishi.feature.tools.lan_transfer.engine.server.IncomingUploadDecision
import com.nanami.koishi.feature.tools.lan_transfer.engine.server.IncomingUploadRequest
import com.nanami.koishi.feature.tools.lan_transfer.engine.settings.LanTransferSettingsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LanTransferEngineReceiveTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun disablingReceiveRejectsPendingIncomingRequestAndStopsService() = runTest {
        val controller = RecordingServiceController()
        val engine = createEngine(controller)

        engine.applyReceiveEnabled(enabled = true, restartDiscoveryAfter = false)
        assertTrue(engine.uiState.value.receiveEnabled)
        assertEquals(1, controller.startCount)

        val request = IncomingUploadRequest(
            sessionId = "session-1",
            peer = LanDevice(
                fingerprint = "fp-peer",
                alias = "Test Mac",
                version = "2.2",
                deviceModel = "Mac",
                deviceType = LanDeviceType.DESKTOP,
                host = "192.168.1.20",
                port = 53317,
                protocol = LanDeviceProtocol.HTTPS,
                download = false,
                lastSeenAt = 0L
            ),
            files = mapOf(
                "file-1" to TransferFileDto(
                    id = "file-1",
                    fileName = "archive.zip",
                    size = 2048L,
                    fileType = "application/zip"
                )
            )
        )

        val decisionDeferred = async { engine.serverCallbacks.onUploadRequested(request) }
        engine.uiState.first { it.incomingRequest is IncomingRequestUi.Files }

        engine.applyReceiveEnabled(enabled = false, restartDiscoveryAfter = false)

        assertEquals(IncomingUploadDecision.Reject, decisionDeferred.await())
        val state = engine.uiState.value
        assertFalse(state.receiveEnabled)
        assertNull(state.incomingRequest)
        assertEquals(TransferItemStatus.CANCELLED, state.transfers.single().status)
        assertEquals(1, controller.stopCount)
    }

    @Test
    fun disablingReceiveWithOngoingAcceptedTransferDoesNotStopServicePrematurely() = runTest {
        val controller = RecordingServiceController()
        val dao = FakeToolStorageDao()
        val settingsRepository = LanTransferSettingsRepository(dao)
        settingsRepository.updateData { it.copy(receiveEnabled = true, autoAcceptKnownDevices = true) }
        val engine = createEngine(controller, settingsRepository)

        engine.applyReceiveEnabled(enabled = true, restartDiscoveryAfter = false)

        val request = IncomingUploadRequest(
            sessionId = "session-active",
            peer = LanDevice(
                fingerprint = "fp-peer-2",
                alias = "Test Phone",
                version = "2.2",
                deviceModel = "Phone",
                deviceType = LanDeviceType.MOBILE,
                host = "192.168.1.21",
                port = 53317,
                protocol = LanDeviceProtocol.HTTPS,
                download = false,
                lastSeenAt = 0L
            ),
            files = mapOf(
                "file-2" to TransferFileDto(
                    id = "file-2",
                    fileName = "video.mp4",
                    size = 4096L,
                    fileType = "video/mp4"
                )
            )
        )
        val decision = engine.serverCallbacks.onUploadRequested(request)
        assertEquals(IncomingUploadDecision.Accept(setOf("file-2")), decision)

        engine.applyReceiveEnabled(enabled = false, restartDiscoveryAfter = false)

        assertFalse(engine.uiState.value.receiveEnabled)
        assertEquals(0, controller.stopCount)
    }

    private fun createEngine(
        controller: RecordingServiceController,
        settingsRepository: LanTransferSettingsRepository = LanTransferSettingsRepository(FakeToolStorageDao())
    ): LanTransferEngine {
        val testContext = TestContext(tempFolder.newFolder("engine-test"))
        val identityStore = LocalSendIdentityStore(testContext)
        val identity = identityStore.get()
        val deviceInfoProvider = LocalDeviceInfoProvider(identityStore)
        val client = LocalSendClient(identity)
        val discovery = DeviceDiscovery(
            context = testContext,
            deviceInfoProvider = deviceInfoProvider,
            client = client
        )
        return LanTransferEngine(
            context = testContext,
            settingsRepository = settingsRepository,
            identityStore = identityStore,
            deviceInfoProvider = deviceInfoProvider,
            client = client,
            discovery = discovery,
            serviceController = controller
        )
    }

    private class RecordingServiceController : LanTransferServiceController {
        var startCount = 0
        var stopCount = 0

        override fun start(context: Context) {
            startCount += 1
        }

        override fun stop(context: Context) {
            stopCount += 1
        }
    }

    private class TestContext(private val dir: File) : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
        override fun getNoBackupFilesDir(): File = dir
        override fun getCacheDir(): File = dir
    }
}
