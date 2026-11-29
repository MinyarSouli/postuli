package com.postuli.app.domain.models

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Règle des filtres appliquée au cache (mêmes règles que GET /offres côté serveur). Données de test fictives. */
class FiltresOffresTest {

    private val aujourdhui = LocalDate.of(2026, 11, 29)

    private fun offre(
        statut: StatutOffre? = StatutOffre.OUVERTE,
        dateLimite: LocalDate? = aujourdhui.plusDays(10),
        domaine: String? = "Informatique",
        ville: String = "Nabeul",
        type: TypeOffre? = TypeOffre.MASTERE_PRO
    ) = Offre(
        id = 1,
        titre = "Offre de test (fictive)",
        type = type,
        domaine = domaine,
        etablissement = Etablissement(id = 1, nom = "Établissement de test", ville = ville, siteWeb = null),
        nbPlaces = 30,
        dateOuverture = aujourdhui.minusDays(5),
        dateLimite = dateLimite,
        statut = statut
    )

    @Test
    fun `ouvertes uniquement accepte une offre ouverte dont la date limite n'est pas depassee`() {
        val filtres = FiltresOffres()
        assertTrue(filtres.accepte(offre(), aujourdhui))
        assertTrue(filtres.accepte(offre(dateLimite = aujourdhui), aujourdhui))
        assertTrue(filtres.accepte(offre(dateLimite = null), aujourdhui))
    }

    @Test
    fun `ouvertes uniquement refuse une offre fermee ou dont la date limite est depassee`() {
        val filtres = FiltresOffres()
        assertFalse(filtres.accepte(offre(statut = StatutOffre.FERMEE), aujourdhui))
        assertFalse(filtres.accepte(offre(dateLimite = aujourdhui.minusDays(1)), aujourdhui))
    }

    @Test
    fun `sans ouvertes uniquement une offre fermee est acceptee`() {
        val filtres = FiltresOffres(ouvertesUniquement = false)
        assertTrue(filtres.accepte(offre(statut = StatutOffre.FERMEE), aujourdhui))
    }

    @Test
    fun `domaine et ville sont compares sans tenir compte des majuscules`() {
        assertTrue(FiltresOffres(domaine = "informatique", ville = "NABEUL").accepte(offre(), aujourdhui))
        assertFalse(FiltresOffres(domaine = "Gestion").accepte(offre(), aujourdhui))
        assertFalse(FiltresOffres(ville = "Tunis").accepte(offre(), aujourdhui))
    }

    @Test
    fun `le filtre type ne garde que le type choisi`() {
        assertTrue(FiltresOffres(type = TypeOffre.MASTERE_PRO).accepte(offre(), aujourdhui))
        assertFalse(FiltresOffres(type = TypeOffre.INGENIEUR).accepte(offre(), aujourdhui))
    }
}
