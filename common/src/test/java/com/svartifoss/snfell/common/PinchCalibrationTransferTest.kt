package com.svartifoss.snfell.common

import com.svartifoss.snfell.proto.PinchCalibrationMessage
import org.junit.Assert.*
import org.junit.Test

class PinchCalibrationTransferTest {
    @Test fun `native is the default and there is no invented calibration`() {
        assertEquals("native", MiscPreferences.WEAR_HAND_GESTURE_MODE.defaultValue)
        assertEquals("screen", MiscPreferences.WEAR_PINCH_SCOPE.defaultValue)
        assertFalse("it costs battery", MiscPreferences.WEAR_PINCH_ARM_DOWN.defaultValue)
        assertEquals("", MiscPreferences.WEAR_PINCH_CALIBRATION.defaultValue)
        assertEquals(100, MiscPreferences.WEAR_PINCH_SENSITIVITY.defaultValue)
        assertEquals(800, MiscPreferences.WEAR_PINCH_MAX_GAP.defaultValue)
        assertEquals(1000, MiscPreferences.WEAR_PINCH_COOLDOWN.defaultValue)
    }
    @Test fun `profile and request round trip unchanged for acknowledgement`() {
        val transfer = PinchCalibrationTransfer("test-123", PinchCalibration(6.0, 0.9, 0.3, 0.5, 0.8, 1.0, 0.1,
                PinchDirection(0.6, 0.8, 0.0), null))
        assertEquals(transfer, PinchCalibrationTransfer.decode(transfer.encode()))
    }

    @Test fun `reject malformed oversized incomplete and invalid profiles`() {
        for (bytes in listOf(ByteArray(0), byteArrayOf(-1), ByteArray(513),
                PinchCalibrationMessage.newBuilder().setRequestId("id").buildPartial().toByteArray(),
                PinchCalibrationMessage.newBuilder().setRequestId("").setProfile("2;6;1;1;0.5;1;1;0.1;;")
                        .build().toByteArray(),
                PinchCalibrationMessage.newBuilder().setRequestId("id").setProfile("2;6;NaN;1;0.5;1;1;0.1;;")
                        .build().toByteArray())) {
            assertNull(PinchCalibrationTransfer.decode(bytes))
        }
    }

    @Test fun `experimental controls and profile are exported global input preferences`() {
        val definitions = listOf(MiscPreferences.WEAR_HAND_GESTURE_MODE, MiscPreferences.WEAR_PINCH_SCOPE,
                MiscPreferences.WEAR_PINCH_ARM_DOWN, MiscPreferences.WEAR_ARM_GESTURE, MiscPreferences.WEAR_ARM_SENSITIVITY,
                MiscPreferences.WEAR_PINCH_SENSITIVITY, MiscPreferences.WEAR_PINCH_MAX_GAP,
                MiscPreferences.WEAR_PINCH_COOLDOWN, MiscPreferences.WEAR_PINCH_CALIBRATION)
        definitions.forEach {
            assertTrue(MiscPreferences.EXPORTABLE.contains(it))
            assertFalse(FaceScopedPreferences.SCOPED_KEYS.contains(it.key))
        }
    }
}
