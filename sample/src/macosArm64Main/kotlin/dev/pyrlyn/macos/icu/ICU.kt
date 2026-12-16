package dev.pyrlyn.macos.icu

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun icuVersion(): String = memScoped {
    val version = allocArray<UByteVar>(U_MAX_VERSION_LENGTH)
    val text = allocArray<ByteVar>(U_MAX_VERSION_STRING_LENGTH)
    u_getVersion(version)
    u_versionToString(version, text)
    text.toKString()
}

@OptIn(ExperimentalForeignApi::class)
private fun MemScope.utf16(text: String): CPointer<UShortVar> =
    allocArray<UShortVar>(text.length + 1).also { buffer ->
        text.forEachIndexed { index, char -> buffer[index] = char.code.toUShort() }
        buffer[text.length] = 0u
    }

@OptIn(ExperimentalForeignApi::class)
fun syntheticUppercaseMatches(): Boolean = memScoped {
    val source = utf16("éa")
    val out = allocArray<UShortVar>(8)
    val status = alloc<UErrorCode.Var>()
    status.value = UErrorCode.U_ZERO_ERROR
    u_toupper('é'.code) == 'É'.code &&
        u_strlen(source) == 2 &&
        u_strToUpper(out, 8, source, 2, "en", status.ptr) == 2 &&
        status.value == UErrorCode.U_ZERO_ERROR &&
        out[0] == 'É'.code.toUShort() && out[1] == 'A'.code.toUShort()
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticRegexMatches(): Boolean = memScoped {
    val patternText = "a[0-9]+"
    val status = alloc<UErrorCode.Var>()
    status.value = UErrorCode.U_ZERO_ERROR
    val regex = uregex_open(utf16(patternText), patternText.length, 0u, null, status.ptr)
        ?: return@memScoped false
    try {
        if (status.value != UErrorCode.U_ZERO_ERROR) return@memScoped false
        val match = utf16("a42")
        uregex_setText(regex, match, 3, status.ptr)
        val matched = uregex_matches(regex, 0, status.ptr).toInt() != 0
        if (status.value != UErrorCode.U_ZERO_ERROR) return@memScoped false
        val mismatch = utf16("aXY")
        uregex_setText(regex, mismatch, 3, status.ptr)
        matched && uregex_matches(regex, 0, status.ptr).toInt() == 0 &&
            status.value == UErrorCode.U_ZERO_ERROR
    } finally {
        uregex_close(regex)
    }
}
