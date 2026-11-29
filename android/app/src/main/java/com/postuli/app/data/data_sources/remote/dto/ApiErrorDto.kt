package com.postuli.app.data.data_sources.remote.dto

import com.google.gson.Gson
import retrofit2.HttpException

/** Format commun des erreurs du backend : {status, code, message, timestamp}. */
data class ApiErrorDto(
    val status: Int?,
    val code: String?,
    val message: String?
)

/**
 * Message lisible d'une erreur HTTP : le message en français envoyé par le serveur s'il existe,
 * sinon le message par défaut donné par l'appelant.
 */
fun HttpException.messageApi(parDefaut: String): String {
    val erreur = try {
        Gson().fromJson(response()?.errorBody()?.string(), ApiErrorDto::class.java)
    } catch (e: Exception) {
        null
    }
    return erreur?.message?.takeIf { it.isNotBlank() } ?: parDefaut
}
