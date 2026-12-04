package com.metrolist.shared.api.lyrics

import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

internal actual fun versaInflate(data: ByteArray): ByteArray? =
    runCatching {
        val inflater = Inflater()
        inflater.setInput(data)
        val out = ByteArrayOutputStream(data.size * 4)
        val buf = ByteArray(8 * 1024)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
        }
        inflater.end()
        out.toByteArray()
    }.getOrNull()
