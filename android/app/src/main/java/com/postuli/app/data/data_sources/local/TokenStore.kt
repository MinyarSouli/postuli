package com.postuli.app.data.data_sources.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.postuli.app.domain.models.Etudiant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Session de l'étudiante, gardée dans DataStore (un petit fichier clé-valeur privé à l'app) :
 * le jeton JWT et les informations affichées sur l'écran Profil, lisibles même hors ligne.
 */
class TokenStore(
    private val dataStore: DataStore<Preferences>
) {
    /** L'étudiante connectée, ou null si aucune session n'est enregistrée. Se met à jour tout seul. */
    val etudiant: Flow<Etudiant?> = dataStore.data.map { prefs ->
        val id = prefs[CLE_ID]
        if (prefs[CLE_TOKEN] == null || id == null) {
            null
        } else {
            Etudiant(
                id = id,
                nom = prefs[CLE_NOM] ?: "",
                prenom = prefs[CLE_PRENOM] ?: "",
                email = prefs[CLE_EMAIL] ?: "",
                role = prefs[CLE_ROLE] ?: ""
            )
        }
    }

    /** Le jeton enregistré, ou null. */
    suspend fun lireToken(): String? = dataStore.data.first()[CLE_TOKEN]

    suspend fun enregistrer(token: String, etudiant: Etudiant) {
        dataStore.edit { prefs ->
            prefs[CLE_TOKEN] = token
            prefs[CLE_ID] = etudiant.id
            prefs[CLE_NOM] = etudiant.nom
            prefs[CLE_PRENOM] = etudiant.prenom
            prefs[CLE_EMAIL] = etudiant.email
            prefs[CLE_ROLE] = etudiant.role
        }
    }

    /** Déconnexion : tout est effacé. */
    suspend fun effacer() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val CLE_TOKEN = stringPreferencesKey("token")
        val CLE_ID = longPreferencesKey("etudiant_id")
        val CLE_NOM = stringPreferencesKey("etudiant_nom")
        val CLE_PRENOM = stringPreferencesKey("etudiant_prenom")
        val CLE_EMAIL = stringPreferencesKey("etudiant_email")
        val CLE_ROLE = stringPreferencesKey("etudiant_role")
    }
}
