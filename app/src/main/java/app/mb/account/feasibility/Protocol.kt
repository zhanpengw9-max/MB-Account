package app.mb.account.feasibility

import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Base64

internal const val TARGET = "api.ipify.org"

internal class Upstream(
    val socks: Boolean,
    val host: String,
    val port: Int,
    private val user: String,
    private val password: String,
) {
    init {
        require(host.isNotBlank() && host.none { it.isWhitespace() || it in "/@" })
        require(port in 1..65535 && user.isEmpty() == password.isEmpty())
        require(socks || ':' !in user)
    }

    fun basic(): String {
        if (user.isEmpty()) return ""
        val token = Base64.getEncoder().encodeToString("$user:$password".toByteArray())
        return "Proxy-Authorization: Basic $token\r\n"
    }

    fun connectRequest() =
        "CONNECT $TARGET:443 HTTP/1.1\r\nHost: $TARGET:443\r\n${basic()}\r\n"

    private fun field(value: String): ByteArray {
        val bytes = value.toByteArray()
        require(bytes.size in 1..255)
        return byteArrayOf(bytes.size.toByte()) + bytes
    }

    fun negotiate(input: InputStream, out: OutputStream, port: Int) {
        if (!socks) {
            if (port == 443) {
                out.write(connectRequest().toByteArray())
                check(readHead(input).first().matches(Regex("HTTP/1\\.[01] 2[0-9]{2}( .*)?")))
            }
            return
        }
        val reader = DataInputStream(input)
        val method = if (user.isEmpty()) 0 else 2
        out.write(byteArrayOf(5, 1, method.toByte()))
        check(reader.readUnsignedByte() == 5 && reader.readUnsignedByte() == method)
        if (method == 2) {
            out.write(byteArrayOf(1) + field(user) + field(password))
            check(reader.readUnsignedShort() == 0x0100)
        }
        out.write(byteArrayOf(5, 1, 0, 3) + field(TARGET) +
            byteArrayOf((port shr 8).toByte(), port.toByte()))
        check(reader.readUnsignedShort() == 0x0500 && reader.readUnsignedByte() == 0)
        val length = when (reader.readUnsignedByte()) {
            1 -> 4
            3 -> reader.readUnsignedByte()
            4 -> 16
            else -> error("ATYP")
        }
        reader.readFully(ByteArray(length + 2))
    }
}

// Never consume bytes belonging to the following TLS stream.
internal fun readHead(input: InputStream): List<String> {
    val head = StringBuilder()
    while (head.length < 16384) {
        val byte = input.read()
        check(byte >= 0)
        head.append(byte.toChar())
        if (head.endsWith("\r\n\r\n")) return head.dropLast(4).toString().split("\r\n")
    }
    error("Header too large")
}
