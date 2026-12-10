package com.lantechbd.onemate.data

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URL
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Catalog P34 and P35: a request, a name lookup and a certificate check that the user starts by hand. Each call sends
 * only what the user typed to the address the user typed, and nothing is kept. All of it blocks: call it off the main thread.
 */
object NetLab {
    class Out(val rows: List<Pair<String, String>>, val error: String? = null)

    private fun err(m: String) = Out(emptyList(), m)
    private val HOST = Regex("^[A-Za-z0-9]([A-Za-z0-9.-]{0,251}[A-Za-z0-9])?$")

    /** The host name inside whatever was typed (a link, a host:port or a bare host), or null. */
    fun cleanHost(typed: String): String? {
        var h = typed.trim().lowercase().removePrefix("https://").removePrefix("http://")
        h = h.substringBefore('/').substringBefore('?').substringBefore('#').substringAfter('@').substringBefore(':')
        return if (HOST.matches(h)) h else null
    }

    private fun fmt(d: Date): String = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(d)

    /** P34: one request with the method, optional header lines (Name: value) and, for POST and PUT, a body. */
    fun api(method: String, typedUrl: String, headers: String, body: String): Out {
        var u = typedUrl.trim()
        if (u.isEmpty()) return err("Type an address, for example https://api.github.com")
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://$u"
        val url = try { URL(u) } catch (e: java.net.MalformedURLException) { return err("This address is not valid") }
        if (cleanHost(url.host) == null && !url.host.contains(':')) return err("This address is not valid")
        if (method !in listOf("GET", "HEAD", "POST", "PUT", "DELETE")) return err("Unknown method")
        val t0 = System.currentTimeMillis()
        return try {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 10000; c.requestMethod = method
            // Redirects are shown, not followed, so the user sees where the address leads
            c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", "OneMate")
            var count = 0
            for (ln in headers.lines()) {
                val k = ln.indexOf(':'); if (k <= 0 || count >= 10) continue
                c.setRequestProperty(ln.substring(0, k).trim(), ln.substring(k + 1).trim()); count++
            }
            if ((method == "POST" || method == "PUT") && body.isNotEmpty()) {
                c.doOutput = true
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val ms = System.currentTimeMillis() - t0
            val stream = if (code in 200..399) c.inputStream else c.errorStream
            val bytes = if (method == "HEAD" || stream == null) ByteArray(0) else stream.use { s ->
                val buf = java.io.ByteArrayOutputStream(); val chunk = ByteArray(8192); var total = 0
                while (total < 65536) { val n = s.read(chunk); if (n < 0) break; buf.write(chunk, 0, n); total += n }
                buf.toByteArray()
            }
            val rows = ArrayList<Pair<String, String>>()
            rows += "status" to "$code ${c.responseMessage ?: ""}".trim()
            rows += "time" to "$ms ms"
            rows += "address" to u
            c.getHeaderField("Location")?.let { rows += "redirect to" to it }
            rows += "response headers" to c.headerFields.filter { it.key != null }.entries.take(30).joinToString("\n") { it.key + ": " + it.value.joinToString(", ") }
            rows += "body read (first 64 KB at most)" to "${bytes.size} bytes"
            if (bytes.isNotEmpty()) rows += "body" to String(bytes, Charsets.UTF_8).take(4000)
            c.disconnect()
            Out(rows)
        } catch (e: java.io.IOException) {
            val m = e.message ?: ""
            err(if (m.contains("Cleartext", ignoreCase = true)) "Plain http is blocked on this phone: use https://" else "Could not reach it: " + (m.ifEmpty { e.javaClass.simpleName }))
        } catch (e: SecurityException) { err("Not allowed: " + (e.message ?: "")) }
    }

    /** P35: the addresses a name resolves to, and how long the lookup took. */
    fun dns(typed: String): Out {
        val h = cleanHost(typed) ?: return err("Type a host name, for example example.com")
        val t0 = System.currentTimeMillis()
        return try {
            val all = InetAddress.getAllByName(h)
            val ms = System.currentTimeMillis() - t0
            val v4 = all.filter { it.address.size == 4 }.map { it.hostAddress ?: "" }
            val v6 = all.filter { it.address.size == 16 }.map { it.hostAddress ?: "" }
            Out(listOf("host" to h, "IPv4" to (if (v4.isEmpty()) "none" else v4.joinToString("\n")), "IPv6" to (if (v6.isEmpty()) "none" else v6.joinToString("\n")), "lookup time" to "$ms ms"))
        } catch (e: java.net.UnknownHostException) { err("The name was not found (or there is no internet)") }
        catch (e: java.io.IOException) { err("Lookup failed: " + (e.message ?: "")) }
    }

    /** P35: the certificate a server shows on port 443 (or host:port), checked against the phone's trusted roots and the name. */
    fun ssl(typed: String): Out {
        val h = cleanHost(typed) ?: return err("Type a host name, for example example.com")
        val port = typed.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/').substringAfter(':', "443").toIntOrNull() ?: 443
        if (port !in 1..65535) return err("The port must be from 1 to 65535")
        return try {
            val sock = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket() as SSLSocket
            sock.use { s ->
                s.connect(InetSocketAddress(h, port), 8000); s.soTimeout = 8000
                val p = s.sslParameters; p.endpointIdentificationAlgorithm = "HTTPS"; s.sslParameters = p
                s.startHandshake()
                val sess = s.session
                val certs = sess.peerCertificates
                val c = certs[0] as X509Certificate
                val days = (c.notAfter.time - System.currentTimeMillis()) / 86_400_000L
                val san = (c.subjectAlternativeNames ?: emptyList()).filter { it.size >= 2 && it[0] == 2 }.map { it[1].toString() }
                Out(listOf(
                    "result" to "The certificate is trusted and matches $h",
                    "subject" to c.subjectX500Principal.name,
                    "issuer" to c.issuerX500Principal.name,
                    "valid from" to fmt(c.notBefore),
                    "valid until" to fmt(c.notAfter),
                    "days left" to (if (days < 0) "expired ${-days} days ago" else "$days days"),
                    "names (SAN)" to (if (san.isEmpty()) "none" else san.take(12).joinToString(", ") + (if (san.size > 12) " …" else "")),
                    "signature" to c.sigAlgName,
                    "protocol · cipher" to sess.protocol + " · " + sess.cipherSuite,
                    "certificates in chain" to certs.size.toString(),
                ))
            }
        } catch (e: javax.net.ssl.SSLException) { err("Certificate problem: " + (e.message ?: e.javaClass.simpleName)) }
        catch (e: java.io.IOException) { err("Could not connect: " + (e.message ?: e.javaClass.simpleName)) }
    }
}
