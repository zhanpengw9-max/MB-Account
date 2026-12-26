package app.mb.account.feasibility

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ProtocolTest {
    @Test fun socksPasswordAndRemoteDns() {
        val reply = byteArrayOf(5, 2, 1, 0, 5, 0, 0, 1, 0, 0, 0, 0, 0, 0)
        val sent = ByteArrayOutputStream()
        Upstream(true, "proxy", 1080, "u", "p").negotiate(reply.inputStream(), sent, 443)
        assertArrayEquals(
            byteArrayOf(5, 1, 2, 1, 1, 117, 1, 112, 5, 1, 0, 3, 13) +
                "api.ipify.org".toByteArray() + byteArrayOf(1, -69),
            sent.toByteArray(),
        )
    }

    @Test fun rejectDowngradeAndBadPassword() {
        val proxy = Upstream(true, "proxy", 1080, "u", "p")
        for (reply in listOf(byteArrayOf(5, 0), byteArrayOf(5, 2, 1, 1))) {
            assertThrows(IllegalStateException::class.java) {
                proxy.negotiate(reply.inputStream(), ByteArrayOutputStream(), 443)
            }
        }
    }

    @Test fun httpConnectAndBoundary() {
        val proxy = Upstream(false, "proxy", 3128, "u", "p")
        val input = "HTTP/1.1 200 OK\r\n\r\nX".byteInputStream()
        val sent = ByteArrayOutputStream()
        proxy.negotiate(input, sent, 443)
        assertEquals(
            "CONNECT api.ipify.org:443 HTTP/1.1\r\nHost: api.ipify.org:443\r\n" +
                "Proxy-Authorization: Basic dTpw\r\n\r\n",
            sent.toString("UTF-8"),
        )
        assertEquals('X'.code, input.read())
        assertThrows(IllegalStateException::class.java) {
            proxy.negotiate("HTTP/1.1 407 Auth\r\n\r\n".byteInputStream(), sent, 443)
        }
    }

    @Test fun stablePerSlot() {
        val first = Probe("a")
        assertEquals(first.agent, Probe("a").agent)
        assertEquals(first.script, Probe("a").script)
        assertNotEquals(first.agent, Probe("b").agent)
        assertNotEquals(first.script, Probe("b").script)
    }
}
