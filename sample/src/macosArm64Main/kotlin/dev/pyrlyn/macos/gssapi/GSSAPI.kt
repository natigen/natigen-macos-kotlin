package dev.pyrlyn.macos.gssapi

import kotlinx.cinterop.*

// 1.2.840.113554.1.2.2, the DER body of the Kerberos 5 mechanism OID.
@OptIn(ExperimentalForeignApi::class)
fun kerberosMechanismMatches(): Boolean {
    val oid = gss_mech_krb5?.pointed ?: return false
    val bytes = oid.elements?.readBytes(oid.length.toInt()) ?: return false
    return bytes.toUByteArray().contentEquals(ubyteArrayOf(0x2au, 0x86u, 0x48u, 0x86u, 0xf7u, 0x12u, 0x01u, 0x02u, 0x02u))
}
