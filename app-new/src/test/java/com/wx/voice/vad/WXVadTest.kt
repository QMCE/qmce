package com.wx.voice.vad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Guards the issue #25 reconstruction: on a JVM (and on any device where
 * libwx-asr-vad.so cannot serve the calls) WXVad must never throw — it must
 * return the same "unavailable" codes TranslateTask routes into its graceful
 * "vadList is empty" path.
 */
class WXVadTest {

    @Test
    fun initWithoutNativeReturnsError() {
        val vad = WXVad()

        assertEquals(1, vad.Init(WXVadParam()))
        assertEquals(1, vad.Init("", ""))
    }

    @Test
    fun offlineProcessWithoutHandleYieldsEmptySkippedData() {
        val vad = WXVad()

        val data = vad.OfflineProcess(shortArrayOf(1, 2, 3, 4), 4L)

        // RET_STATE == 1 makes TranslateTask skip addAll; the list must stay empty.
        assertEquals(1, data.RET_STATE)
        assertNotNull(data.offline_odata)
        assertEquals(0, data.offline_odata.size)
        assertEquals(1, vad.OnlineProcess(shortArrayOf(1, 2), 2L, 0).RET_STATE)
        assertNotNull(vad.GetOnlineProcessDataSize())
        assertEquals(1, vad.Reset())
        assertEquals(1, vad.Release())
    }

    @Test
    fun pcmConversionIsLittleEndianRoundTrip() {
        val samples = shortArrayOf(0, 1, -1, 258, Short.MIN_VALUE, Short.MAX_VALUE)

        val bytes = Utils.toByteArray(samples)
        assertEquals(samples.size * 2, bytes.size)

        val back = Utils.toShortArray(bytes)
        assertArrayEqualsCompat(samples, back)

        // Explicit little-endian check: 0x0102 -> [0x02, 0x01]
        assertEquals(2.toByte(), bytes[6])
        assertEquals(1.toByte(), bytes[7])
    }

    @Test
    fun vadDataOfflineListIsUsableImmediately() {
        val data = WXVadData()
        val seg = WXVadSeg()
        seg.mbtm = 10L
        seg.metm = 20L

        assertNotNull(data.offline_odata)
        data.OfflineOutDataAdd(seg)
        assertEquals(1, data.offline_odata.size)
        assertSame(seg, data.offline_odata[0])

        data.OutDataInit(3)
        assertEquals(3, data.online_odata.size)
    }

    private fun assertArrayEqualsCompat(expected: ShortArray, actual: ShortArray) {
        assertEquals(expected.toList(), actual.toList())
    }
}
