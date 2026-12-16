package dev.pyrlyn.macos.apr

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun versionPair(): Pair<String?, String?> = apr_version_string()?.toKString() to apu_version_string()?.toKString()

@OptIn(ExperimentalForeignApi::class)
fun syntheticBase64RoundTrip(): Boolean = memScoped {
    val input = "hello"
    val encoded = allocArray<ByteVar>(apr_base64_encode_len(input.length))
    apr_base64_encode(encoded, input, input.length)
    val text = encoded.toKString()
    val decoded = allocArray<ByteVar>(apr_base64_decode_len(text))
    apr_base64_decode(decoded, text)
    text == "aGVsbG8=" && decoded.toKString() == input
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticPatternMatches(): Boolean =
    apr_fnmatch("sample-?.txt", "sample-a.txt", 0) == APR_SUCCESS &&
        apr_fnmatch("sample-?.txt", "sample-ab.txt", 0) == APR_FNM_NOMATCH

@OptIn(ExperimentalForeignApi::class)
fun syntheticHttpDateMatches(): Boolean =
    apr_date_parse_http("Sun, 06 Nov 1994 08:49:37 GMT") == 784111777000000L &&
        apr_date_parse_http("not-a-date") == 0L

@OptIn(ExperimentalForeignApi::class)
fun syntheticCStringMatches(): Boolean = memScoped {
    val number = alloc<LongVar>()
    apr_cstr_casecmp("Example", "example") == 0 &&
        apr_cstr_casecmp("example", "other") != 0 &&
        apr_cstr_atoi64(number.ptr, "-42") == APR_SUCCESS && number.value == -42L &&
        apr_cstr_atoi64(number.ptr, "not-a-number") != APR_SUCCESS
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticEntityEscapingMatches(): Boolean = memScoped {
    val text = "A&B"
    val length = alloc<ULongVar>()
    if (apr_escape_entity(null, text, text.length.toLong(), 0, length.ptr) != APR_SUCCESS ||
        length.value != 8uL) return@memScoped false
    val buffer = allocArray<ByteVar>(length.value.toInt())
    apr_escape_entity(buffer, text, text.length.toLong(), 0, length.ptr) == APR_SUCCESS &&
        buffer.toKString() == "A&amp;B"
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticPrecompiledPatternMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            // APR retains the pattern input; keep its native storage alive until the pool is destroyed.
            val patternText = "cat".cstr.getPointer(this)
            val pattern = apr_strmatch_precompile(pool.value, patternText, 1) ?: return@memScoped false
            val compare = pattern.pointed.compare ?: return@memScoped false
            val text = "a cat sat".cstr.getPointer(this)
            val noMatch = "a dog sat".cstr.getPointer(this)
            val result = compare(pattern, text, 9uL)
            result?.toKString() == "cat sat" && compare(pattern, noMatch, 9uL) == null
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticNaturalSortMatches(): Boolean =
    apr_strnatcmp("file2", "file10") < 0 &&
        apr_strnatcmp("file10", "file2") > 0 &&
        apr_strnatcasecmp("FILE2", "file2") == 0

@OptIn(ExperimentalForeignApi::class)
fun syntheticHashMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            val table = apr_hash_make(pool.value) ?: return@memScoped false
            // The table retains key/value pointers; both remain alive through pool destruction.
            val key = "sample".cstr.getPointer(this)
            val value = "local".cstr.getPointer(this)
            val absent = "absent".cstr.getPointer(this)
            apr_hash_set(table, key, 6L, value)
            if (apr_hash_count(table) != 1u ||
                apr_hash_get(table, key, 6L)?.reinterpret<ByteVar>()?.toKString() != "local" ||
                apr_hash_get(table, absent, 6L) != null) return@memScoped false
            apr_hash_set(table, key, 6L, null)
            apr_hash_count(table) == 0u && apr_hash_get(table, key, 6L) == null
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticUuidRoundTrip(): Boolean = memScoped {
    val text = "00000000-0000-0000-0000-000000000042"
    val uuid = alloc<apr_uuid_t>()
    val out = allocArray<ByteVar>(APR_UUID_FORMATTED_LENGTH + 1)
    if (apr_uuid_parse(uuid.ptr, text) != APR_SUCCESS) return@memScoped false
    apr_uuid_format(out, uuid.ptr)
    out.toKString() == text && apr_uuid_parse(uuid.ptr, "not-a-uuid") != APR_SUCCESS
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticAtomicMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            if (apr_atomic_init(pool.value) != APR_SUCCESS) return@memScoped false
            val value = alloc<UIntVar>()
            apr_atomic_set32(value.ptr, 2u)
            apr_atomic_read32(value.ptr) == 2u &&
                apr_atomic_inc32(value.ptr) == 2u &&
                apr_atomic_add32(value.ptr, 4u) == 3u &&
                apr_atomic_read32(value.ptr) == 7u &&
                apr_atomic_dec32(value.ptr) != 0 && apr_atomic_read32(value.ptr) == 6u
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticEncodingMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            val converter = alloc<CPointerVar<cnames.structs.apr_xlate_t>>()
            if (apr_xlate_open(converter.ptr, "ISO-8859-1", "UTF-8", pool.value) != APR_SUCCESS)
                return@memScoped false
            val input = "é".cstr.getPointer(this)
            val output = allocArray<ByteVar>(4)
            val inputLeft = alloc<ULongVar>()
            val outputLeft = alloc<ULongVar>()
            inputLeft.value = 2uL
            outputLeft.value = 4uL
            val converted = apr_xlate_conv_buffer(converter.value, input, inputLeft.ptr, output, outputLeft.ptr)
            val closed = apr_xlate_close(converter.value)
            converted == APR_SUCCESS && closed == APR_SUCCESS && inputLeft.value == 0uL &&
                outputLeft.value == 3uL && output[0].toUByte() == 0xe9u.toUByte()
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticAprXmlMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            val parser = apr_xml_parser_create(pool.value) ?: return@memScoped false
            val text = "<sample><item/></sample>"
            val input = text.cstr.getPointer(this)
            if (apr_xml_parser_feed(parser, input, text.length.toULong()) != APR_SUCCESS)
                return@memScoped false
            val doc = alloc<CPointerVar<apr_xml_doc>>()
            if (apr_xml_parser_done(parser, doc.ptr) != APR_SUCCESS) return@memScoped false
            val root = doc.value?.pointed?.root ?: return@memScoped false
            root.pointed.name?.toKString() == "sample" &&
                root.pointed.first_child?.pointed?.name?.toKString() == "item"
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticQueueMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            val queue = alloc<CPointerVar<cnames.structs.apr_queue_t>>()
            if (apr_queue_create(queue.ptr, 1u, pool.value) != APR_SUCCESS) return@memScoped false
            val text = "local".cstr.getPointer(this)
            val output = alloc<COpaquePointerVar>()
            apr_queue_size(queue.value) == 0u &&
                apr_queue_trypush(queue.value, text) == APR_SUCCESS &&
                apr_queue_size(queue.value) == 1u &&
                apr_queue_trypush(queue.value, text) == APR_EAGAIN &&
                apr_queue_trypop(queue.value, output.ptr) == APR_SUCCESS &&
                output.value?.reinterpret<ByteVar>()?.toKString() == "local" &&
                apr_queue_size(queue.value) == 0u &&
                apr_queue_trypop(queue.value, output.ptr) == APR_EAGAIN
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticArgvMatches(): Boolean = memScoped {
    if (apr_initialize() != APR_SUCCESS) return@memScoped false
    try {
        val pool = alloc<CPointerVar<cnames.structs.apr_pool_t>>()
        if (apr_pool_create_ex(pool.ptr, null, null, null) != APR_SUCCESS) return@memScoped false
        try {
            val args = listOf("sample", "-a", "-b", "local")
            val argv = allocArray<CPointerVar<ByteVar>>(args.size + 1)
            args.forEachIndexed { index, text -> argv[index] = text.cstr.getPointer(this) }
            argv[args.size] = null
            val options = alloc<CPointerVar<apr_getopt_t>>()
            if (apr_getopt_init(options.ptr, pool.value, args.size, argv) != APR_SUCCESS)
                return@memScoped false
            val option = alloc<ByteVar>()
            val argument = alloc<CPointerVar<ByteVar>>()
            apr_getopt(options.value, "ab:", option.ptr, argument.ptr) == APR_SUCCESS &&
                option.value.toInt() == 'a'.code &&
                apr_getopt(options.value, "ab:", option.ptr, argument.ptr) == APR_SUCCESS &&
                option.value.toInt() == 'b'.code && argument.value?.toKString() == "local" &&
                apr_getopt(options.value, "ab:", option.ptr, argument.ptr) == APR_EOF
        } finally {
            apr_pool_destroy(pool.value)
        }
    } finally {
        apr_terminate()
    }
}
