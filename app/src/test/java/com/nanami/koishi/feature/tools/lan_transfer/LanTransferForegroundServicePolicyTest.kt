package com.nanami.koishi.feature.tools.lan_transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanTransferForegroundServicePolicyTest {

    @Test
    fun resolveServiceActionWaitsWhileLoadingWhenDisabled() {
        val state = LanTransferUiState(
            receiveEnabled = false,
            isLoading = true
        )

        assertEquals(LanTransferServiceAction.WAIT_FOR_INITIALIZATION, resolveServiceAction(state))
    }

    @Test
    fun resolveServiceActionStopsWhenLoadedAndDisabledWithNoActiveTransfers() {
        val state = LanTransferUiState(
            receiveEnabled = false,
            isLoading = false,
            transfers = listOf(
                TransferItemUi(
                    id = "1",
                    fileName = "done.zip",
                    direction = TransferDirection.RECEIVING,
                    progress = 1f,
                    status = TransferItemStatus.DONE
                ),
                TransferItemUi(
                    id = "2",
                    fileName = "cancelled.zip",
                    direction = TransferDirection.SENDING,
                    progress = 0.5f,
                    status = TransferItemStatus.CANCELLED
                )
            )
        )

        assertEquals(LanTransferServiceAction.STOP, resolveServiceAction(state))
    }

    @Test
    fun resolveServiceActionKeepsActiveWhenReceiveEnabledOrTransferInProgress() {
        val receiveOnly = LanTransferUiState(
            receiveEnabled = true,
            isLoading = false
        )
        val transferOnly = LanTransferUiState(
            receiveEnabled = false,
            isLoading = false,
            transfers = listOf(
                TransferItemUi(
                    id = "1",
                    fileName = "photo.jpg",
                    direction = TransferDirection.SENDING,
                    progress = 0.3f,
                    status = TransferItemStatus.IN_PROGRESS
                )
            )
        )

        assertEquals(LanTransferServiceAction.KEEP_ACTIVE, resolveServiceAction(receiveOnly))
        assertEquals(LanTransferServiceAction.KEEP_ACTIVE, resolveServiceAction(transferOnly))
    }

    @Test
    fun resolveNotificationSpecHidesProgressBarWhenIdle() {
        val state = LanTransferUiState(receiveEnabled = true, isLoading = false)
        val spec = resolveNotificationSpec(state)

        assertEquals(LanTransferNotificationContent.Idle, spec.content)
        assertNull(spec.progressPercent)
        assertNull(spec.cancelTransferId)
    }

    @Test
    fun resolveNotificationSpecIncludesPeerAliasForIncomingFilesAndText() {
        val filesState = LanTransferUiState(
            receiveEnabled = true,
            incomingRequest = IncomingRequestUi.Files(
                sessionId = "s1",
                peerAlias = "Pixel 9",
                fileCount = 3,
                totalBytes = 1024L
            ),
            transfers = listOf(
                TransferItemUi(
                    id = "f1",
                    fileName = "a.txt",
                    direction = TransferDirection.RECEIVING,
                    progress = 0f,
                    status = TransferItemStatus.IN_PROGRESS,
                    sessionId = "s1"
                )
            )
        )
        val filesSpec = resolveNotificationSpec(filesState)
        assertEquals(LanTransferNotificationContent.IncomingFiles("Pixel 9", 3), filesSpec.content)
        assertNull(filesSpec.progressPercent)
        assertNull(filesSpec.cancelTransferId)

        val textState = LanTransferUiState(
            receiveEnabled = true,
            incomingRequest = IncomingRequestUi.Text(
                sessionId = "s2",
                peerAlias = "MacBook Pro",
                text = "hello"
            )
        )
        val textSpec = resolveNotificationSpec(textState)
        assertEquals(LanTransferNotificationContent.IncomingText("MacBook Pro"), textSpec.content)
        assertNull(textSpec.progressPercent)
        assertNull(textSpec.cancelTransferId)
    }

    @Test
    fun resolveNotificationSpecTracksDirectionActiveCountAndClampsPercent() {
        val multiState = LanTransferUiState(
            receiveEnabled = true,
            transfers = listOf(
                TransferItemUi(
                    id = "queued",
                    fileName = "first.bin",
                    direction = TransferDirection.SENDING,
                    progress = 0f,
                    status = TransferItemStatus.IN_PROGRESS
                ),
                TransferItemUi(
                    id = "active",
                    fileName = "second.bin",
                    direction = TransferDirection.SENDING,
                    progress = 0.64f,
                    status = TransferItemStatus.IN_PROGRESS
                ),
                TransferItemUi(
                    id = "done",
                    fileName = "finished.bin",
                    direction = TransferDirection.SENDING,
                    progress = 1f,
                    status = TransferItemStatus.DONE
                )
            )
        )

        val multiSpec = resolveNotificationSpec(multiState)
        assertEquals(
            LanTransferNotificationContent.TransferProgress(
                fileName = "second.bin",
                direction = TransferDirection.SENDING,
                progressPercent = 64,
                activeCount = 2
            ),
            multiSpec.content
        )
        assertEquals(64, multiSpec.progressPercent)
        assertEquals("active", multiSpec.cancelTransferId)

        val clampedState = LanTransferUiState(
            receiveEnabled = true,
            transfers = listOf(
                TransferItemUi(
                    id = "over",
                    fileName = "receive.bin",
                    direction = TransferDirection.RECEIVING,
                    progress = 1.4f,
                    status = TransferItemStatus.IN_PROGRESS
                )
            )
        )

        val clampedSpec = resolveNotificationSpec(clampedState)
        assertEquals(
            LanTransferNotificationContent.TransferProgress(
                fileName = "receive.bin",
                direction = TransferDirection.RECEIVING,
                progressPercent = 100,
                activeCount = 1
            ),
            clampedSpec.content
        )
        assertEquals(100, clampedSpec.progressPercent)
        assertEquals("over", clampedSpec.cancelTransferId)
    }
}
