package com.swordfish.lemuroid.app.shared.game

import com.swordfish.lemuroid.lib.storage.RomFiles
import timber.log.Timber
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.zip.ZipInputStream

/**
 * Lemuroid-S: works out which controller layout a game wants, for the "Automatic" controller type.
 *
 * - Mega Drive / Genesis and Mega-CD: the cartridge or disc header lists the controllers the game
 *   supports ('6' for the 6-button pad, 'J' for the 3-button one), like OpenEmu does, plus OpenEmu's
 *   list of 6-button games whose header doesn't say so. When the header gives no controller, or
 *   can't be read (CHD discs), the game gets 6 buttons.
 * - Arcade (FinalBurn Neo, MAME 2003-Plus): the core tells which buttons the game uses.
 * - WonderSwan: the cartridge footer says whether the game is played held vertically.
 */
object AutomaticControllerDetector {
    /** Sega header: controllers the game supports (16 bytes from 0x190). */
    private const val IO_SUPPORT_OFFSET = 0x190
    private const val IO_SUPPORT_LENGTH = 16
    private const val SMD_HEADER = 512
    private const val SMD_BLOCK = 16384
    private const val READ_BYTES = SMD_HEADER + SMD_BLOCK

    fun segaSixButtons(
        gameFiles: RomFiles,
        title: String,
    ): Boolean {
        if (normalize(title) in SIX_BUTTON_TITLES) return true
        val io = runCatching { readIoSupport(gameFiles) }.onFailure { Timber.w(it) }.getOrNull()
        return when {
            io == null -> true
            '6' in io -> true
            'J' in io -> false
            else -> true
        }
    }

    /** RETRO_DEVICE_ID_JOYPAD_ B, Y, A, X, L, R: the six buttons an arcade game can use. */
    private val ARCADE_BUTTONS = setOf(0, 1, 8, 9, 10, 11)

    /** null when the core said nothing about the game's buttons. */
    fun arcadeSixButtons(joypadButtons: IntArray): Boolean? {
        if (joypadButtons.isEmpty()) return null
        return joypadButtons.count { it in ARCADE_BUTTONS } >= 5
    }

    /**
     * WonderSwan: the last 10 bytes of the ROM are its footer; bit 0 of its 7th byte is set for games
     * played vertically (the core reads the same footer, but ignores that bit). null: unreadable.
     */
    fun wonderSwanVertical(gameFiles: RomFiles): Boolean? =
        runCatching {
            val virtual = gameFiles as? RomFiles.Virtual ?: return null
            val entry = virtual.files.firstOrNull() ?: return null
            val channel = FileInputStream(entry.fd.fileDescriptor).channel
            val tail =
                if (virtual.archiveEntry != null && entry.filePath.endsWith(".zip", ignoreCase = true)) {
                    readZipEntryTail(channel, virtual.archiveEntry!!, WS_FOOTER)
                } else {
                    val size = channel.size()
                    if (size < WS_FOOTER) return null
                    val buffer = ByteBuffer.allocate(WS_FOOTER)
                    channel.read(buffer, size - WS_FOOTER)
                    buffer.array().takeIf { buffer.position() == WS_FOOTER }
                }
            tail?.let { it[6].toInt() and 1 == 1 }
        }.onFailure { Timber.w(it) }.getOrNull()

    private const val WS_FOOTER = 10

    private fun readZipEntryTail(
        channel: FileChannel,
        name: String,
        length: Int,
    ): ByteArray? {
        ZipInputStream(PositionalInputStream(channel)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: return null
                if (entry.name != name) continue
                val ring = ByteArray(length)
                val chunk = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = zip.read(chunk)
                    if (read <= 0) break
                    for (i in 0 until read) ring[((total + i) % length).toInt()] = chunk[i]
                    total += read
                }
                if (total < length) return null
                return ByteArray(length) { ring[((total + it) % length).toInt()] }
            }
        }
    }

    private fun readIoSupport(gameFiles: RomFiles): String? {
        val virtual = gameFiles as? RomFiles.Virtual ?: return null
        virtual.files.forEach { entry ->
            val channel = FileInputStream(entry.fd.fileDescriptor).channel
            // Not closed: closing would close the game's file, which the emulator still uses.
            val head =
                if (virtual.archiveEntry != null && entry.filePath.endsWith(".zip", ignoreCase = true)) {
                    readZipEntryHead(channel, virtual.archiveEntry!!)
                } else {
                    readHead(channel)
                }
            if (head != null) ioSupportOf(head, entry.filePath)?.let { return it }
        }
        return null
    }

    private fun ioSupportOf(
        head: ByteArray,
        name: String,
    ): String? {
        fun text(
            at: Int,
            value: String,
        ) = head.size >= at + value.length && String(head, at, value.length, Charsets.ISO_8859_1) == value

        val base =
            when {
                text(0x100, "SEGA") -> 0

                text(0x0, "SEGADISCSYSTEM") -> 0

                // A raw CD sector (2352 bytes) starts with 16 bytes of sync and address.
                text(0x10, "SEGADISCSYSTEM") -> 0x10

                name.endsWith(".smd", ignoreCase = true) || isSmd(head) -> return smdIoSupport(head)

                else -> return null
            }
        val start = base + IO_SUPPORT_OFFSET
        if (head.size < start + IO_SUPPORT_LENGTH) return null
        return String(head, start, IO_SUPPORT_LENGTH, Charsets.ISO_8859_1)
    }

    private fun isSmd(head: ByteArray) = head.size > 9 && head[8] == 0xAA.toByte() && head[9] == 0xBB.toByte()

    /** .smd ROMs are interleaved in 16 KB blocks: odd bytes in the first half, even ones in the second. */
    private fun smdIoSupport(head: ByteArray): String? {
        if (head.size < READ_BYTES) return null
        val bytes =
            ByteArray(IO_SUPPORT_LENGTH) { i ->
                val offset = IO_SUPPORT_OFFSET + i
                val half = SMD_BLOCK / 2
                val index = if (offset % 2 == 0) half + offset / 2 else offset / 2
                head[SMD_HEADER + index]
            }
        return String(bytes, Charsets.ISO_8859_1)
    }

    private fun readHead(channel: FileChannel): ByteArray? {
        val buffer = ByteBuffer.allocate(READ_BYTES)
        var position = 0L
        while (buffer.hasRemaining()) {
            val read = channel.read(buffer, position)
            if (read <= 0) break
            position += read
        }
        return buffer.array().copyOf(buffer.position()).takeIf { it.isNotEmpty() }
    }

    private fun readZipEntryHead(
        channel: FileChannel,
        name: String,
    ): ByteArray? {
        ZipInputStream(PositionalInputStream(channel)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: return null
                if (entry.name != name) continue
                val out = ByteArray(READ_BYTES)
                var total = 0
                while (total < out.size) {
                    val read = zip.read(out, total, out.size - total)
                    if (read <= 0) break
                    total += read
                }
                return out.copyOf(total)
            }
        }
    }

    /** Reads a file from the start without moving its shared position (the emulator's). */
    private class PositionalInputStream(
        private val channel: FileChannel,
    ) : InputStream() {
        private var position = 0L

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) <= 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(
            b: ByteArray,
            off: Int,
            len: Int,
        ): Int {
            val read = channel.read(ByteBuffer.wrap(b, off, len), position)
            if (read > 0) position += read
            return read
        }

        // The channel belongs to the game's file: left open.
        override fun close() = Unit
    }

    private fun normalize(title: String) =
        title
            .replace(Regex("\\(.*?\\)|\\[.*?]"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")

    /**
     * 6-button games whose header doesn't list the 6-button pad (from OpenEmu's Genesis Plus GX core).
     * Compared without regions, punctuation or case.
     */
    private val SIX_BUTTON_TITLES =
        listOf(
            "Batman Forever",
            "Boogerman - A Pick and Flick Adventure",
            "Coach K College Basketball",
            "Comix Zone",
            "Davis Cup Tennis ~ Davis Cup World Tour",
            "Davis Cup World Tour",
            "Davis Cup II",
            "Dragon Ball Z - Buyuu Retsuden",
            "Dragon Ball Z - L'Appel du Destin",
            "Duke Nukem 3D",
            "Greatest Heavyweights",
            "Lost Vikings, The",
            "Marsupilami",
            "Mortal Kombat",
            "Nightmare Circus",
            "Shaq-Fu",
            "Shinobi III - Return of the Ninja Master",
            "Super Shinobi II, The",
            "Skeleton Krew",
            "Street Racer",
            "TechnoClash",
            "Urban Strike",
            "WWF Royal Rumble",
        ).map(::normalize).toSet()
}
