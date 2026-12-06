package com.sid_imp.leaf.fastboot

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AdbSyncTest {

    @Test
    fun `encodePathRequest writes 8-byte little-endian header and utf8 path`() {
        val packet = AdbSyncCodec.encodePathRequest(AdbSyncConstants.ID_LIST, "/sdcard/Download")
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(AdbSyncConstants.ID_LIST, buf.int)
        assertEquals(16, buf.int)
        val pathBytes = ByteArray(16)
        buf.get(pathBytes)
        assertEquals("/sdcard/Download", String(pathBytes, Charsets.UTF_8))
    }

    @Test
    fun `encodeSendSpec appends comma and octal file mode`() {
        val packet = AdbSyncCodec.encodeSendSpec("/tmp/rom.zip", AdbSyncConstants.DEFAULT_FILE_MODE)
        val buf = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(AdbSyncConstants.ID_SEND, buf.int)
        val len = buf.int
        val payload = ByteArray(len)
        buf.get(payload)
        assertEquals("/tmp/rom.zip,33188", String(payload, Charsets.UTF_8))
    }

    @Test
    fun `parseStatResponse handles existing directory and missing file`() {
        val dirBytes = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(AdbSyncConstants.ID_STAT)
            .putInt(AdbSyncConstants.S_IFDIR or 0x1ED)
            .putInt(4096)
            .putInt(1_700_000_000)
            .array()
        val stat = AdbSyncCodec.parseStatResponse(dirBytes)
        assertNotNull(stat)
        assertTrue(stat!!.exists)
        assertTrue(stat.isDirectory)
        assertEquals(4096L, stat.size)

        val missingBytes = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(AdbSyncConstants.ID_STAT)
            .putInt(0)
            .putInt(0)
            .putInt(0)
            .array()
        val missing = AdbSyncCodec.parseStatResponse(missingBytes)
        assertNotNull(missing)
        assertFalse(missing!!.exists)
    }

    @Test
    fun `parseDentHeader parses entry metadata and rejects invalid tag`() {
        val dentBytes = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(AdbSyncConstants.ID_DENT)
            .putInt(AdbSyncConstants.S_IFREG or 0x1A4)
            .putInt(1048576)
            .putInt(1_700_000_123)
            .putInt(8)
            .array()
        val parsed = AdbSyncCodec.parseDentHeader(dentBytes)
        assertNotNull(parsed)
        assertEquals(1048576L, parsed!!.first.size)
        assertFalse(parsed.first.isDirectory)
        assertEquals(8, parsed.second)

        val badBytes = ByteArray(20)
        assertNull(AdbSyncCodec.parseDentHeader(badBytes))
    }

    @Test
    fun `encodeDataHeader and encodeDone produce expected 8-byte frames`() {
        val dataHdr = AdbSyncCodec.encodeDataHeader(65536)
        assertArrayEquals(
            ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(AdbSyncConstants.ID_DATA)
                .putInt(65536)
                .array(),
            dataHdr
        )

        val done = AdbSyncCodec.encodeDone(123456)
        assertArrayEquals(
            ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(AdbSyncConstants.ID_DONE)
                .putInt(123456)
                .array(),
            done
        )
    }
}
