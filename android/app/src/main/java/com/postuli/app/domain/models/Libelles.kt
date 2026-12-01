package com.postuli.app.domain.models

import java.text.Normalizer

/**
 * Noms de domaines et de villes (correctif 06) : « Informatique », « informatique » et « INFORMATIQUE  » sont le
 * même domaine. Même règle que le serveur (common/Libelles.java) : la clé ignore majuscules, accents et espaces
 * en trop ; dans une liste, on garde la première écriture rencontrée.
 */
fun cleLibelle(texte: String?): String =
    Normalizer.normalize(texte.orEmpty(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .replace(Regex("\\s+"), " ")
        .trim()

/** Vrai si les deux noms désignent la même chose (« Génie civil » et « genie  civil »). */
fun memeLibelle(a: String?, b: String?): Boolean = a != null && b != null && cleLibelle(a) == cleLibelle(b)

/** Valeurs sans doublon d'écriture, espaces nettoyés, triées (menus du filtre, propositions des préférences). */
fun libellesDistincts(valeurs: List<String?>): List<String> =
    valeurs.mapNotNull { it?.trim()?.replace(Regex("\\s+"), " ") }
        .filter { it.isNotEmpty() }
        .distinctBy { cleLibelle(it) }
        .sortedBy { cleLibelle(it) }

/**
 * Domaines toujours proposés dans les préférences (correctif 06), en plus des domaines des offres reçues.
 * Ce sont de simples propositions de saisie, pas des données d'établissements.
 */
val DOMAINES_DE_BASE = listOf(
    "informatique", "réseaux et télécommunications", "multimédia", "génie électrique", "génie mécanique",
    "génie civil", "gestion", "finance", "marketing", "mathématiques", "physique", "chimie", "biologie"
)
