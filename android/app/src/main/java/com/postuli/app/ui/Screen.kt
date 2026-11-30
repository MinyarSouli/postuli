package com.postuli.app.ui

/** Les routes de navigation de l'application (même principe que Screen dans Crypto). */
sealed class Screen(val route: String) {
    data object SplashScreen : Screen("splash_screen")
    data object ConnexionScreen : Screen("connexion_screen")
    data object InscriptionScreen : Screen("inscription_screen")
    data object OffreListScreen : Screen("offre_list_screen")
    data object OffreDetailScreen : Screen("offre_detail_screen")
    data object DossierScreen : Screen("dossier_screen")
    data object InfosPersonnellesScreen : Screen("infos_personnelles_screen")
    data object ParcoursScreen : Screen("parcours_screen")
    data object DocumentsScreen : Screen("documents_screen")
    data object PreferencesScreen : Screen("preferences_screen")
    data object CandidatureListScreen : Screen("candidature_list_screen")
    data object ProfilScreen : Screen("profil_screen")
    data object AutofillScreen : Screen("autofill_screen")
    data object ParametresServeurScreen : Screen("parametres_serveur_screen")
}
