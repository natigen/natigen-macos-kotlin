package dev.pyrlyn.macos.xmltree

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun syntheticTreeRoundTrip(): Boolean = memScoped {
    val version = "1.0".cstr.getPointer(this).reinterpret<UByteVar>()
    val name = "sample".cstr.getPointer(this).reinterpret<UByteVar>()
    val doc = xmlNewDoc(version) ?: return@memScoped false
    try {
        val root = xmlNewNode(null, name) ?: return@memScoped false
        xmlDocSetRootElement(doc, root)
        val returned = xmlDocGetRootElement(doc)
        returned == root && xmlStrEqual(returned?.pointed?.name, name) == 1
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun MemScope.xmlChars(text: String): CPointer<UByteVar> =
    text.cstr.getPointer(this).reinterpret<UByteVar>()

@OptIn(ExperimentalForeignApi::class)
fun syntheticXPathMatches(): Boolean = memScoped {
    val doc = xmlNewDoc(xmlChars("1.0")) ?: return@memScoped false
    try {
        val root = xmlNewNode(null, xmlChars("sample")) ?: return@memScoped false
        xmlDocSetRootElement(doc, root)
        val context = xmlXPathNewContext(doc) ?: return@memScoped false
        try {
            val result = xmlXPathEvalExpression(xmlChars("count(/sample)"), context)
                ?: return@memScoped false
            try {
                result.pointed.floatval == 1.0
            } finally {
                xmlXPathFreeObject(result)
            }
        } finally {
            xmlXPathFreeContext(context)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticWriterMatches(): Boolean = memScoped {
    val buffer = xmlBufferCreate() ?: return@memScoped false
    try {
        val writer = xmlNewTextWriterMemory(buffer, 0) ?: return@memScoped false
        val written = try {
            xmlTextWriterStartElement(writer, xmlChars("sample")) >= 0 &&
                xmlTextWriterWriteString(writer, xmlChars("hello & world")) >= 0 &&
                xmlTextWriterEndElement(writer) >= 0 && xmlTextWriterFlush(writer) >= 0
        } finally {
            xmlFreeTextWriter(writer)
        }
        written && xmlBufferContent(buffer)?.reinterpret<ByteVar>()?.toKString() ==
            "<sample>hello &amp; world</sample>"
    } finally {
        xmlBufferFree(buffer)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticCharacterValidityMatches(): Boolean =
    xmlIsChar('A'.code.toUInt()) == 1 && xmlIsChar(0x00E9u) == 1 &&
        xmlIsChar(0u) == 0 && xmlIsChar(0xD800u) == 0

@OptIn(ExperimentalForeignApi::class)
fun syntheticRelativeUriMatches(): Boolean {
    val uri = xmlParseURI("sample/notes#section") ?: return false
    return try {
        uri.pointed.scheme == null && uri.pointed.server == null &&
            uri.pointed.path?.toKString() == "sample/notes" &&
            uri.pointed.fragment?.toKString() == "section"
    } finally {
        xmlFreeURI(uri)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticXmlPatternMatches(): Boolean = memScoped {
    val doc = xmlNewDoc(xmlChars("1.0")) ?: return@memScoped false
    try {
        val root = xmlNewNode(null, xmlChars("sample")) ?: return@memScoped false
        xmlDocSetRootElement(doc, root)
        val child = xmlNewChild(root, null, xmlChars("other"), null) ?: return@memScoped false
        val pattern = xmlPatterncompile(xmlChars("sample"), null, XML_PATTERN_DEFAULT.toInt(), null)
            ?: return@memScoped false
        try {
            xmlPatternMatch(pattern, root) == 1 && xmlPatternMatch(pattern, child) == 0
        } finally {
            xmlFreePattern(pattern)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticUnicodeCategoryMatches(): Boolean =
    xmlUCSIsCatL('A'.code) == 1 && xmlUCSIsCatL('é'.code) == 1 &&
        xmlUCSIsCatL('4'.code) == 0

@OptIn(ExperimentalForeignApi::class)
fun syntheticReaderMatches(): Boolean = memScoped {
    val source = "<sample><item/></sample>"
    // The reader may retain the input; keep native storage alive through reader disposal.
    val input = source.cstr.getPointer(this)
    val reader = xmlReaderForMemory(input, source.length, null, null, XML_PARSE_NONET.toInt())
        ?: return@memScoped false
    try {
        val names = mutableListOf<String>()
        var next = xmlTextReaderRead(reader)
        while (next == 1) {
            if (xmlTextReaderNodeType(reader) == xmlReaderTypes.XML_READER_TYPE_ELEMENT.value.toInt()) {
                val name = xmlTextReaderConstName(reader)?.reinterpret<ByteVar>()?.toKString()
                    ?: return@memScoped false
                names.add(name)
            }
            next = xmlTextReaderRead(reader)
        }
        next == 0 && names == listOf("sample", "item")
    } finally {
        xmlFreeTextReader(reader)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticSaveMatches(): Boolean = memScoped {
    val doc = xmlNewDoc(xmlChars("1.0")) ?: return@memScoped false
    try {
        val root = xmlNewNode(null, xmlChars("sample")) ?: return@memScoped false
        xmlDocSetRootElement(doc, root)
        val buffer = xmlBufferCreate() ?: return@memScoped false
        try {
            val context = xmlSaveToBuffer(buffer, "UTF-8", XML_SAVE_NO_DECL.toInt())
                ?: return@memScoped false
            val saved = xmlSaveDoc(context, doc)
            val closed = xmlSaveClose(context)
            saved >= 0 && closed >= 0 &&
                xmlBufferContent(buffer)?.reinterpret<ByteVar>()?.toKString()?.trimEnd('\n') == "<sample/>"
        } finally {
            xmlBufferFree(buffer)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticHtmlMatches(): Boolean = memScoped {
    val source = "<html><body><p>hello</p></body></html>"
    val doc = htmlReadMemory(source, source.length, null, "UTF-8", HTML_PARSE_NONET.toInt())
        ?: return@memScoped false
    try {
        val context = xmlXPathNewContext(doc) ?: return@memScoped false
        try {
            val result = xmlXPathEvalExpression(xmlChars("count(/html/body/p)"), context)
                ?: return@memScoped false
            try {
                result.pointed.floatval == 1.0
            } finally {
                xmlXPathFreeObject(result)
            }
        } finally {
            xmlXPathFreeContext(context)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticCanonicalXmlMatches(): Boolean = memScoped {
    val release = xmlFree ?: return@memScoped false
    val doc = xmlNewDoc(xmlChars("1.0")) ?: return@memScoped false
    try {
        val root = xmlNewNode(null, xmlChars("sample")) ?: return@memScoped false
        xmlDocSetRootElement(doc, root)
        if (xmlNewProp(root, xmlChars("z"), xmlChars("2")) == null ||
            xmlNewProp(root, xmlChars("a"), xmlChars("1")) == null) return@memScoped false
        val output = alloc<CPointerVar<UByteVar>>()
        output.value = null
        val length = xmlC14NDocDumpMemory(
            doc, null, xmlC14NMode.XML_C14N_1_0.value.toInt(), null, 0, output.ptr
        )
        val text = output.value ?: return@memScoped false
        try {
            val expected = "<sample a=\"1\" z=\"2\"></sample>"
            length == expected.length && text.reinterpret<ByteVar>().toKString() == expected
        } finally {
            release(text)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticXsdMatches(): Boolean = memScoped {
    val specification = """<xs:schema xmlns:xs="http://www.w3.org/2001/XMLSchema"><xs:element name="sample" type="xs:integer"/></xs:schema>"""
    val parser = xmlSchemaNewMemParserCtxt(specification.cstr.getPointer(this), specification.length)
        ?: return@memScoped false
    val schema = try { xmlSchemaParse(parser) } finally { xmlSchemaFreeParserCtxt(parser) }
        ?: return@memScoped false
    try {
        val context = xmlSchemaNewValidCtxt(schema) ?: return@memScoped false
        try {
            val good = "<sample>42</sample>"
            val bad = "<sample>invalid</sample>"
            val valid = xmlReadMemory(good, good.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val accepted = try { xmlSchemaValidateDoc(context, valid) == 0 } finally { xmlFreeDoc(valid) }
            val invalid = xmlReadMemory(bad, bad.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val rejected = try { xmlSchemaValidateDoc(context, invalid) > 0 } finally { xmlFreeDoc(invalid) }
            accepted && rejected
        } finally {
            xmlSchemaFreeValidCtxt(context)
        }
    } finally {
        xmlSchemaFree(schema)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticRelaxNgMatches(): Boolean = memScoped {
    val specification = """<element xmlns="http://relaxng.org/ns/structure/1.0" name="sample"><empty/></element>"""
    val parser = xmlRelaxNGNewMemParserCtxt(specification.cstr.getPointer(this), specification.length)
        ?: return@memScoped false
    val schema = try { xmlRelaxNGParse(parser) } finally { xmlRelaxNGFreeParserCtxt(parser) }
        ?: return@memScoped false
    try {
        val context = xmlRelaxNGNewValidCtxt(schema) ?: return@memScoped false
        try {
            val good = "<sample/>"
            val bad = "<other/>"
            val valid = xmlReadMemory(good, good.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val accepted = try { xmlRelaxNGValidateDoc(context, valid) == 0 } finally { xmlFreeDoc(valid) }
            val invalid = xmlReadMemory(bad, bad.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val rejected = try { xmlRelaxNGValidateDoc(context, invalid) > 0 } finally { xmlFreeDoc(invalid) }
            accepted && rejected
        } finally {
            xmlRelaxNGFreeValidCtxt(context)
        }
    } finally {
        xmlRelaxNGFree(schema)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticSchemaTypeMatches(): Boolean = memScoped {
    val type = xmlSchemaGetBuiltInType(xmlSchemaValType.XML_SCHEMAS_INTEGER)
        ?: return@memScoped false
    xmlSchemaValidatePredefinedType(type, xmlChars("42"), null) == 0 &&
        xmlSchemaValidatePredefinedType(type, xmlChars("not-a-number"), null) > 0 // -1 is an internal error, not a rejection
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticHtmlDumpMatches(): Boolean = memScoped {
    val release = xmlFree ?: return@memScoped false
    val source = "<html><body><p>hello</p></body></html>"
    val doc = htmlReadMemory(source, source.length, null, "UTF-8", HTML_PARSE_NONET.toInt())
        ?: return@memScoped false
    try {
        val output = alloc<CPointerVar<UByteVar>>()
        val size = alloc<IntVar>()
        output.value = null
        htmlDocDumpMemory(doc, output.ptr, size.ptr)
        val data = output.value ?: return@memScoped false
        try {
            val text = data.reinterpret<ByteVar>().toKString()
            size.value == text.encodeToByteArray().size && text.contains("<p>hello</p>")
        } finally {
            release(data)
        }
    } finally {
        xmlFreeDoc(doc)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticXmlRegexpMatches(): Boolean = memScoped {
    val regexp = xmlRegexpCompile(xmlChars("a[0-9]+")) ?: return@memScoped false
    try {
        xmlRegexpExec(regexp, xmlChars("a42")) == 1 &&
            xmlRegexpExec(regexp, xmlChars("abc")) == 0
    } finally {
        xmlRegFreeRegexp(regexp)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticAutomataMatches(): Boolean = memScoped {
    val automata = xmlNewAutomata() ?: return@memScoped false
    val regexp = try {
        val initial = xmlAutomataGetInitState(automata) ?: return@memScoped false
        val final = xmlAutomataNewTransition(automata, initial, null, xmlChars("sample"), null)
            ?: return@memScoped false
        if (xmlAutomataSetFinalState(automata, final) != 0) return@memScoped false
        xmlAutomataCompile(automata)
    } finally {
        xmlFreeAutomata(automata)
    } ?: return@memScoped false
    try {
        val accepted = xmlRegNewExecCtxt(regexp, null, null) ?: return@memScoped false
        val matches = try {
            xmlRegExecPushString(accepted, xmlChars("sample"), null) == 1 &&
                xmlRegExecPushString(accepted, null, null) == 1
        } finally {
            xmlRegFreeExecCtxt(accepted)
        }
        val rejected = xmlRegNewExecCtxt(regexp, null, null) ?: return@memScoped false
        val misses = try {
            xmlRegExecPushString(rejected, xmlChars("other"), null) < 0
        } finally {
            xmlRegFreeExecCtxt(rejected)
        }
        matches && misses
    } finally {
        xmlRegFreeRegexp(regexp)
    }
}

@OptIn(ExperimentalForeignApi::class)
fun syntheticSchematronMatches(): Boolean = memScoped {
    val specification = """<schema xmlns="http://purl.oclc.org/dsdl/schematron"><pattern id="sample"><rule context="sample"><assert test="@count = '1'">Expected count</assert></rule></pattern></schema>"""
    val parser = xmlSchematronNewMemParserCtxt(specification.cstr.getPointer(this), specification.length)
        ?: return@memScoped false
    val schema = try { xmlSchematronParse(parser) } finally { xmlSchematronFreeParserCtxt(parser) }
        ?: return@memScoped false
    try {
        val context = xmlSchematronNewValidCtxt(schema, XML_SCHEMATRON_OUT_QUIET.toInt())
            ?: return@memScoped false
        try {
            val good = """<sample count="1"/>"""
            val bad = """<sample count="2"/>"""
            val valid = xmlReadMemory(good, good.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val accepted = try { xmlSchematronValidateDoc(context, valid) == 0 } finally { xmlFreeDoc(valid) }
            val invalid = xmlReadMemory(bad, bad.length, null, "UTF-8", XML_PARSE_NONET.toInt())
                ?: return@memScoped false
            val rejected = try { xmlSchematronValidateDoc(context, invalid) > 0 } finally { xmlFreeDoc(invalid) }
            accepted && rejected
        } finally {
            xmlSchematronFreeValidCtxt(context)
        }
    } finally {
        xmlSchematronFree(schema)
    }
}
