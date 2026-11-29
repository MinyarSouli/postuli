package com.postuli.app.domain.models

/**
 * Formats de fichier acceptés pour les pièces, reconnus par leurs premiers octets (« signature »),
 * exactement comme le serveur : on ne se fie jamais au nom du fichier.
 */
enum class FormatFichier(val typeMime: String, val extension: String, private val signature: ByteArray) {
    PDF("application/pdf", "pdf", byteArrayOf('%'.code.toByte(), 'P'.code.toByte(), 'D'.code.toByte(), 'F'.code.toByte(), '-'.code.toByte())),
    JPEG("image/jpeg", "jpg", byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())),
    PNG("image/png", "png", byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A));

    companion object {
        /** Nombre d'octets à lire au début du fichier pour reconnaître son format. */
        const val TAILLE_SIGNATURE = 8

        /** Le format dont la signature correspond au début du fichier, ou null s'il n'est pas reconnu. */
        fun detecter(debut: ByteArray): FormatFichier? = entries.firstOrNull { format ->
            debut.size >= format.signature.size &&
                format.signature.indices.all { debut[it] == format.signature[it] }
        }
    }
}
