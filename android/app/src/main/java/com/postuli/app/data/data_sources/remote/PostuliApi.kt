package com.postuli.app.data.data_sources.remote

import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.remote.dto.AuthResponseDto
import com.postuli.app.data.data_sources.remote.dto.BatchRequestDto
import com.postuli.app.data.data_sources.remote.dto.BatchResultDto
import com.postuli.app.data.data_sources.remote.dto.CandidatureDto
import com.postuli.app.data.data_sources.remote.dto.CandidatureRequestDto
import com.postuli.app.data.data_sources.remote.dto.DeviceRequestDto
import com.postuli.app.data.data_sources.remote.dto.DocumentDto
import com.postuli.app.data.data_sources.remote.dto.DossierDto
import com.postuli.app.data.data_sources.remote.dto.DossierRequestDto
import com.postuli.app.data.data_sources.remote.dto.LoginRequestDto
import com.postuli.app.data.data_sources.remote.dto.MappingDto
import com.postuli.app.data.data_sources.remote.dto.OffreDetailDto
import com.postuli.app.data.data_sources.remote.dto.OffreDto
import com.postuli.app.data.data_sources.remote.dto.RegisterRequestDto
import com.postuli.app.data.data_sources.remote.dto.StatutRequestDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** Les routes de l'API Postuli (préfixe /api/v1 dans Constants.BASE_URL), comme CoinPaprikaApi dans Crypto. */
interface PostuliApi {
    @POST("auth/register")
    suspend fun register(@Body requete: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body requete: LoginRequestDto): AuthResponseDto

    /** Liste filtrée ; un paramètre null n'est pas envoyé (filtre ignoré par le serveur). */
    @GET("offres")
    suspend fun getOffres(
        @Query("domaine") domaine: String?,
        @Query("type") type: String?,
        @Query("ville") ville: String?,
        @Query("ouvertes") ouvertes: Boolean?
    ): List<OffreDto>

    @GET("offres/{${Constants.PARAM_OFFRE_ID}}")
    suspend fun getOffreById(@Path(Constants.PARAM_OFFRE_ID) offreId: Long): OffreDetailDto

    /** Dossier de l'étudiante connectée (identifiée par le jeton, jamais par l'URL). */
    @GET("dossier")
    suspend fun getDossier(): DossierDto

    @PUT("dossier")
    suspend fun putDossier(@Body requete: DossierRequestDto): DossierDto

    /** Téléversement d'une pièce (multipart : partie « type » en texte, partie « fichier »). */
    @Multipart
    @POST("dossier/documents")
    suspend fun televerserDocument(
        @Part("type") type: RequestBody,
        @Part fichier: MultipartBody.Part
    ): DocumentDto

    /** 204 si supprimée ; Response permet de lire le code (404 = déjà absente) sans exception. */
    @DELETE("dossier/documents/{id}")
    suspend fun supprimerDocument(@Path("id") documentId: Long): Response<Unit>

    /** Mes candidatures, la date limite la plus proche d'abord. */
    @GET("candidatures")
    suspend fun getCandidatures(): List<CandidatureDto>

    /** Postuler à une offre (BF16) ; le score est celui du juge de l'app, enregistré sans recalcul. */
    @POST("candidatures")
    suspend fun postuler(@Body requete: CandidatureRequestDto): CandidatureDto

    /** Postuler à plusieurs offres (BF17) : un refus n'annule pas les autres. */
    @POST("candidatures/batch")
    suspend fun postulerGroupe(@Body requete: BatchRequestDto): BatchResultDto

    /** Mise à jour du statut par l'étudiante (section 10). */
    @PATCH("candidatures/{id}/statut")
    suspend fun changerStatut(@Path("id") candidatureId: Long, @Body requete: StatutRequestDto): CandidatureDto

    /** Enregistre le jeton FCM du téléphone pour recevoir les notifications push (204). */
    @POST("devices")
    suspend fun enregistrerAppareil(@Body requete: DeviceRequestDto): Response<Unit>

    /** Formulaire de l'établissement de l'offre et correspondance de ses champs (BF24) ; 404 si inconnu. */
    @GET("autofill/offres/{${Constants.PARAM_OFFRE_ID}}")
    suspend fun getFormulaireOffre(@Path(Constants.PARAM_OFFRE_ID) offreId: Long): MappingDto

    /** Envoi automatique par le serveur, UNIQUEMENT sur le faux site (BF25) → candidature ENVOYEE_CONFIRMEE. */
    @POST("candidatures/{id}/envoi-automatique")
    suspend fun envoyerAutomatiquement(@Path("id") candidatureId: Long): CandidatureDto
}
