package dev.pyrlyn.macos.ldaputf8

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun syntheticUnicodeRoundTrip(): Boolean = memScoped {
    val expected = 0x00E9
    val buffer = allocArray<ByteVar>(8)
    val size = ldap_x_ucs4_to_utf8(expected, buffer)
    size == 2 && buffer[0].toUByte() == 0xc3u.toUByte() &&
        buffer[1].toUByte() == 0xa9u.toUByte() &&
        ldap_x_utf8_to_ucs4("é") == expected &&
        ldap_x_utf8_to_ucs4(buffer) == expected
}
