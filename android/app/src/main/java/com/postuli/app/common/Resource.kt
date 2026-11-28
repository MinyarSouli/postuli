package com.postuli.app.common

/** Résultat d'une opération émis par les use cases : en cours, réussi (avec la donnée) ou en erreur (avec un message). */
sealed class Resource<T>(val data: T? = null, val message: String? = null) {
    class Success<T>(data: T) : Resource<T>(data)
    class Error<T>(message: String, data: T? = null) : Resource<T>(data, message)
    class Loading<T>(data: T? = null) : Resource<T>(data)
}
