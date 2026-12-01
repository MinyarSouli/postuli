package com.postuli.app.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Pré-remplissage (BF24) : valeurs tirées du dossier (mêmes règles que le serveur) et adresse joignable. Données FICTIVES. */
class FormulaireTest {

    private val etudiant = Etudiant(1, "Test", "Fictive", "test@example.com", "ETUDIANT")
    private val dossier = Dossier(cin = "00000000", dateNaissance = LocalDate.of(2004, 3, 12), moyL2 = 13.25, moyL3 = 14.0)

    private fun formulaire(vararg champs: Pair<String, String>) = FormulaireAutofill(
        siteId = 1, url = "http://localhost:8080/demo/iset-b/candidature", envoiAutomatique = true,
        champs = champs.map { CorrespondanceChamp(it.first, it.second) }
    )

    @Test
    fun `valeurs - noms du site, formats HTML, champs vides ou inconnus ignores`() {
        val valeurs = valeursPourFormulaire(
            formulaire(
                "nomFamille" to "nom", "courriel" to "email", "numCin" to "cin", "naissance" to "dateNaissance",
                "moy3" to "moyL3", "moy2" to "moyL2", "moy1" to "moyL1", "inconnu" to "pointure"
            ),
            dossier, etudiant
        )
        assertEquals(
            linkedMapOf(
                "nomFamille" to "Test", "courriel" to "test@example.com", "numCin" to "00000000",
                "naissance" to "2004-03-12", "moy3" to "14", "moy2" to "13.25"
            ),
            valeurs
        )
    }

    @Test
    fun `adresse - localhost remplace par l'adresse du PC, autre site inchange`() {
        val base = "http://192.168.1.111:8080/api/v1/"
        assertEquals(
            "http://192.168.1.111:8080/demo/iset-a/candidature?appel=4",
            adresseJoignable("http://localhost:8080/demo/iset-a/candidature?appel=4", base)
        )
        assertEquals(
            "https://inscription.exemple.invalid/formulaire",
            adresseJoignable("https://inscription.exemple.invalid/formulaire", base)
        )
    }

    @Test
    fun `numero de dossier - lu sur la page de confirmation, rien ailleurs`() {
        assertEquals("ISETA-7KQ2ZD", numeroDossierDepuisUrl("http://192.168.1.111:8080/demo/iset-a/confirmation/ISETA-7KQ2ZD"))
        assertEquals("ISETB-2E6JBD", numeroDossierDepuisUrl("http://127.0.0.1:8080/demo/iset-b/confirmation/isetb-2e6jbd/"))
        assertNull(numeroDossierDepuisUrl("http://192.168.1.111:8080/demo/iset-a/candidature?appel=4"))
        assertNull(numeroDossierDepuisUrl(null))
        assertNull(numeroDossierDepuisUrl("pas une adresse"))
    }
}
