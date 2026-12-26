package app.mb.account.feasibility

import java.io.Closeable
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
import kotlin.concurrent.thread

internal class Forwarder(
    private val proxy: Upstream,
    private val failed: () -> Unit,
) : Closeable {
    private val listener = ServerSocket()
    private val sockets = ConcurrentHashMap.newKeySet<Socket>()
    private val slots = Semaphore(8)
    @Volatile var receivedTunnel = false
        private set

    private fun track(socket: Socket): Socket {
        sockets.add(socket)
        if (listener.isClosed) {
            socket.close()
            error("Closed")
        }
        socket.soTimeout = 15000
        return socket
    }

    private fun upstream(port: Int): Socket {
        // Only the configured proxy is ever dialled.
        val socket = track(Socket(Proxy.NO_PROXY))
        socket.connect(InetSocketAddress(proxy.host, proxy.port), 10000)
        proxy.negotiate(socket.getInputStream(), socket.getOutputStream(), port)
        return socket
    }

    fun start(ready: (Int) -> Unit) {
        thread {
            try {
                listener.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0))
                upstream(443).use { sockets.remove(it) }
                ready(listener.localPort)
                while (!listener.isClosed) {
                    val client = track(listener.accept())
                    if (!slots.tryAcquire()) {
                        client.close()
                        sockets.remove(client)
                        continue
                    }
                    thread {
                        try {
                            client.use { serve(it) }
                        } catch (_: Exception) {
                            if (!listener.isClosed) failed()
                        } finally {
                            sockets.remove(client)
                            slots.release()
                        }
                    }
                }
            } catch (_: Exception) {
                if (!listener.isClosed) failed()
            }
        }
    }

    private fun serve(client: Socket) {
        val input = client.getInputStream().buffered()
        input.mark(1)
        if (input.read() < 0) return
        input.reset()
        val request = readHead(input).first().split(' ')
        if (request.size != 3 || request[2] != "HTTP/1.1") return
        val (method, address) = request
        val tunnel = method == "CONNECT" && address == "$TARGET:443"
        // The probe needs only one origin. Rebuild plain GET/HEAD without
        // forwarding arbitrary client headers or pipelined requests.
        if (!tunnel && !(method in listOf("GET", "HEAD") &&
                address in listOf("http://$TARGET/", "http://$TARGET/?format=json"))) return
        val remote = upstream(if (tunnel) 443 else 80)
        try {
            remote.use {
                val output = client.getOutputStream()
                val send = remote.getOutputStream()
                if (tunnel) {
                    receivedTunnel = true
                    output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    thread {
                        try { input.copyTo(send) } catch (_: Exception) { }
                        try { remote.shutdownOutput() } catch (_: Exception) { }
                    }
                } else {
                    val path = if (proxy.socks) address.removePrefix("http://$TARGET") else address
                    val auth = if (proxy.socks) "" else proxy.basic()
                    send.write(("$method $path HTTP/1.1\r\nHost: $TARGET\r\n" +
                        "${auth}Connection: close\r\n\r\n").toByteArray())
                }
                remote.getInputStream().copyTo(output)
            }
        } finally {
            sockets.remove(remote)
        }
    }

    override fun close() {
        listener.close()
        sockets.forEach { try { it.close() } catch (_: Exception) { } }
        sockets.clear()
    }
}
