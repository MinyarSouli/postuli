package com.postuli.app.data.data_sources.local.entities

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Convertit les listes et la formule en JSON (et inversement) pour les ranger dans une colonne texte de Room. */
internal val gson = Gson()

/** Relit un texte JSON du cache ; TypeToken dit à Gson quel type reconstruire (ex. List<String>). */
internal inline fun <reified T> String.depuisJson(): T = gson.fromJson(this, object : TypeToken<T>() {}.type)
