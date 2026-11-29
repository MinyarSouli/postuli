package com.postuli.app.ui.autofill.ui_elements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le script injecté dans la WebView : les valeurs du dossier ne peuvent pas casser ni détourner le JavaScript. */
class ScriptRemplissageTest {

    @Test
    fun `texte sur - guillemets, antislash, retours a la ligne et balises echappes`() {
        assertEquals("\"L'\\\"école\\\"\"", jsonChaine("L'\"école\""))
        assertEquals("\"a\\\\b\\nc\"", jsonChaine("a\\b\nc"))
        assertEquals("\"\\u003c/script\\u003e\"", jsonChaine("</script>"))
    }

    @Test
    fun `script - un objet avec chaque champ et sa valeur`() {
        val script = scriptRemplissage(linkedMapOf("nom" to "Test", "moy3" to "14"))
        assertTrue(script.contains("({\"nom\":\"Test\",\"moy3\":\"14\"});"))
        assertTrue(script.contains("getElementsByName(k)"))
    }
}
