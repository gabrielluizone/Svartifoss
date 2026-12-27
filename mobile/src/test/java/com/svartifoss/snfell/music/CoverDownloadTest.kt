package com.svartifoss.snfell.music

import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketException
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [QueueArtworkResolver.download] against a server on this machine.
 *
 * A cover is asked for under an address of our own making, with the size the watch needs written
 * into it. The server not having that size used to mean no cover at all, although the player had
 * published an address that worked.
 */
class CoverDownloadTest {
    private val asked = mutableListOf<String>()
    private val pictures = mutableMapOf<String, ByteArray>()
    private val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
    private val server = Thread({
        while (true) {
            val client = try {
                socket.accept()
            } catch (_: SocketException) {
                return@Thread // closed at the end of the test
            }
            client.use {
                val request = it.getInputStream().bufferedReader(Charsets.US_ASCII)
                val path = request.readLine()?.split(' ')?.getOrNull(1) ?: return@use
                while (!request.readLine().isNullOrEmpty()) Unit
                synchronized(asked) { asked += path }
                if (path == "/hangs-up") return@use
                val picture = pictures[path]
                val status = if (picture == null) "404 Not Found" else "200 OK"
                val body = picture ?: "no such size".toByteArray()
                it.getOutputStream().apply {
                    write("HTTP/1.1 $status\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                            .toByteArray(Charsets.US_ASCII))
                    write(body)
                    flush()
                }
            }
        }
    }, "cover-server").apply {
        isDaemon = true
        start()
    }

    private fun address(path: String) = "http://127.0.0.1:${socket.localPort}$path"

    @After
    fun closeServer() {
        socket.close()
        server.join(2_000)
    }

    @Test
    fun theResizedCoverIsEnoughWhenTheServerHasIt() {
        pictures["/large"] = byteArrayOf(1, 2, 3)
        pictures["/published"] = byteArrayOf(9)
        assertArrayEquals(byteArrayOf(1, 2, 3),
                QueueArtworkResolver.download(listOf(address("/large"), address("/published"))))
        assertEquals(listOf("/large"), asked)
    }

    @Test
    fun aSizeTheServerDoesNotHaveLeavesThePublishedCover() {
        pictures["/published"] = byteArrayOf(9)
        assertArrayEquals(byteArrayOf(9),
                QueueArtworkResolver.download(listOf(address("/large"), address("/published"))))
        assertEquals(listOf("/large", "/published"), asked)
    }

    @Test
    fun aServerWithNeitherGivesNoCover() {
        assertNull(QueueArtworkResolver.download(listOf(address("/large"), address("/published"))))
    }

    /** Offline, the second address would only wait for the same timeout again. */
    @Test
    fun aConnectionThatFailsIsNotTriedUnderTheOtherAddress() {
        pictures["/published"] = byteArrayOf(9)
        assertNull(QueueArtworkResolver.download(listOf(address("/hangs-up"), address("/published"))))
        assertFalse("/published" in asked)
    }
}
