package com.melendez.caelum.util

import java.net.URI

/**
 * Recognises hosts that live on the local network. Android 17 gates local network access behind
 * the ACCESS_LOCAL_NETWORK runtime permission, so the assistant settings ask for it when the
 * configured endpoint looks local.
 */
object LocalNetworkAddress {
    private val localIpv4 =
        Regex("^(?:10\\.|192\\.168\\.|169\\.254\\.|127\\.|172\\.(?:1[6-9]|2[0-9]|3[01])\\.)")

    /** True when [url] points at a loopback, site-local or link-local address. */
    fun isLocal(url: String): Boolean {
        val normalised = url.trim().let { if (it.contains("://")) it else "http://$it" }
        val host = runCatching { URI(normalised).host }.getOrNull()?.lowercase() ?: return false
        return host == "localhost" ||
                host.endsWith(".local") ||
                localIpv4.containsMatchIn(host) ||
                host.startsWith("[fc") ||
                host.startsWith("[fd") ||
                host.startsWith("[fe")
    }
}
