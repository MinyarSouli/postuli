package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reconnaissance du format par les premiers octets, et formats acceptés par pièce (mêmes règles que le serveur). */
class FormatFichierTest {

    @Test
    fun `les signatures PDF, JPEG et PNG sont reconnues`() {
        assertEquals(FormatFichier.PDF, FormatFichier.detecter("%PDF-1.7".toByteArray()))
        assertEquals(FormatFichier.JPEG, FormatFichier.detecter(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals(
            FormatFichier.PNG,
            FormatFichier.detecter(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A))
        )
    }

    @Test
    fun `un texte renomme en pdf ou un fichier trop court n'est pas reconnu`() {
        assertNull(FormatFichier.detecter("Bonjour".toByteArray()))
        assertNull(FormatFichier.detecter("%PD".toByteArray()))
    }

    @Test
    fun `formats acceptes par piece`() {
        assertTrue(FormatFichier.JPEG in TypeDocument.CIN.formats)
        assertTrue(FormatFichier.PNG in TypeDocument.PHOTO.formats)
        assertFalse(FormatFichier.PDF in TypeDocument.PHOTO.formats)
        assertEquals(setOf(FormatFichier.PDF), TypeDocument.RELEVE_L3.formats)
        assertFalse(TypeDocument.LETTRE.obligatoire)
        assertEquals("PDF, JPEG ou PNG", TypeDocument.CIN.formatsAcceptes)
    }
}
