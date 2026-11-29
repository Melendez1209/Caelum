package com.melendez.caelum.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkAddressKtTest {

    @Test
    fun lanAddressesAreRecognised() {
        listOf(
            "http://192.168.1.10:8000",
            "https://10.0.0.5/v1",
            "http://172.16.0.2",
            "172.31.255.254:1234",
            "http://169.254.1.1",
            "http://localhost:8000",
            "http://printer.local",
            "http://[fd00::1]:8000",
            "http://[fe80::1]"
        ).forEach { url -> assertTrue(url, LocalNetworkAddress.isLocal(url)) }
    }

    @Test
    fun publicAddressesAreNotRecognised() {
        listOf(
            "https://api.example.com",
            "http://8.8.8.8",
            "https://172.32.0.1",
            "https://11.0.0.1",
            "not a url",
            ""
        ).forEach { url -> assertFalse(url, LocalNetworkAddress.isLocal(url)) }
    }
}
