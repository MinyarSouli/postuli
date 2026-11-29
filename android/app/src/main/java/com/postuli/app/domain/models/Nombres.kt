package com.postuli.app.domain.models

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Arrondi à 2 décimales (section 10), au plus proche (0,005 → 0,01).
 * Sert avant toute comparaison : un calcul qui donne 11,99999999 doit valoir 12.
 * BigDecimal.valueOf part de l'écriture décimale du nombre (et non de sa valeur binaire approchée).
 */
fun arrondir2(valeur: Double): Double = BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP).toDouble()

/** Nombre écrit à la française, sans zéros inutiles : 13.5 → « 13,5 », 12.0 → « 12 ». */
fun enFrancais(valeur: Double): String =
    DecimalFormat("0.##", DecimalFormatSymbols(Locale.FRANCE)).format(valeur)

/** Texte saisi ou reçu de l'API → nombre (« 12,5 » et « 12.5 » acceptés), ou null. */
fun nombreDepuis(texte: String): Double? = texte.trim().replace(',', '.').toDoubleOrNull()
