package dev.pyrlyn.macos.ldapschema

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun syntheticAttributeMatches(): Boolean = memScoped {
    val code = alloc<IntVar>()
    val error = alloc<CPointerVar<ByteVar>>()
    val oid = "1.2.3.4"
    val attribute = ldap_str2attributetype(
        "( $oid NAME 'sampleAttribute' SYNTAX 1.3.6.1.4.1.1466.115.121.1.15 )",
        code.ptr, error.ptr, LDAP_SCHEMA_ALLOW_NONE
    ) ?: return@memScoped false
    try {
        attribute.pointed.at_oid?.toKString() == oid &&
            attribute.pointed.at_names?.get(0)?.toKString() == "sampleAttribute"
    } finally {
        ldap_attributetype_free(attribute)
    }
}
