package com.apnagames.teenpatti.data

import java.util.zip.CRC32

/**
 * Computes a public player tag identical to the server's ComputePlayerTag() in
 * server/internal/auth/player_tag.go.
 *
 * Format: #XXXXXXXX (8 uppercase hex digits).
 * Algorithm: CRC32-IEEE of the UTF-8 bytes of userId.
 * Java's java.util.zip.CRC32 uses the same IEEE polynomial as Go's crc32.ChecksumIEEE.
 *
 * Works offline — no server call needed. Same userId always → same tag.
 */
fun computePlayerTagLocally(userId: String): String {
    val crc = CRC32()
    crc.update(userId.toByteArray(Charsets.UTF_8))
    // Mask to 32-bit unsigned to avoid sign-extension when formatting
    return "#%08X".format(crc.value and 0xFFFFFFFFL)
}
