package com.postuli.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.postuli.app.common.Constants
import com.postuli.app.ui.auth.ui_elements.ConnexionScreen
import com.postuli.app.ui.autofill.ui_elements.AutofillScreen
import com.postuli.app.ui.auth.ui_elements.InscriptionScreen
import com.postuli.app.ui.candidature_list.ui_elements.CandidatureListScreen
import com.postuli.app.ui.dossier.ui_elements.DocumentsScreen
import com.postuli.app.ui.dossier.ui_elements.DossierScreen
import com.postuli.app.ui.dossier.ui_elements.InfosPersonnellesScreen
import com.postuli.app.ui.dossier.ui_elements.ParcoursScreen
import com.postuli.app.ui.dossier.ui_elements.PreferencesScreen
import com.postuli.app.ui.offre_detail.ui_elements.OffreDetailScreen
import com.postuli.app.ui.offre_list.ui_elements.OffreListScreen
import com.postuli.app.ui.parametres_serveur.ui_elements.ParametresServeurScreen
import com.postuli.app.ui.profil.ui_elements.ProfilScreen
import com.postuli.app.ui.splash.ui_elements.SplashScreen
import com.postuli.app.ui.theme.PostuliTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Unique activité de l'application : elle applique le thème et contient le NavHost (comme dans Crypto),
 * dans un Scaffold qui affiche la barre du bas sur les 4 écrans principaux.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Le contenu s'étend sous les barres système ; chaque écran gère lui-même l'espace de la barre d'état
        enableEdgeToEdge()
        // Nouvelles offres vérifiées toutes les 30 s, SEULEMENT quand l'app est visible (STARTED) : la boucle
        // s'arrête quand l'app passe en arrière-plan, et reprend à son retour (correctif 03)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { mainViewModel.verifierEnBoucle() }
        }
        setContent {
            PostuliTheme {
                val navController = rememberNavController()
                val entreeActuelle by navController.currentBackStackEntryAsState()
                val routeActuelle = entreeActuelle?.destination?.route

                // Session disparue (déconnexion, ou jeton refusé par le serveur → AuthInterceptor l'a effacée) :
                // retour à la connexion, pile vidée. Rien à faire sur les écrans publics (démarrage, connexion, inscription).
                val estConnecte = mainViewModel.estConnecte.value
                // Android 13+ : demander l'autorisation des notifications une fois connectée (rappels, nouvelles offres)
                val demandeNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(estConnecte) {
                    if (estConnecte == true && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        demandeNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                LaunchedEffect(estConnecte) {
                    val route = navController.currentDestination?.route
                    if (estConnecte == false && route != null && route !in ROUTES_PUBLIQUES) {
                        navController.navigate(Screen.ConnexionScreen.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (afficherBarreDuBas(routeActuelle)) {
                            PostuliBottomBar(
                                routeActuelle = routeActuelle,
                                onOngletClick = { route -> allerAOnglet(navController, route) }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.SplashScreen.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(route = Screen.SplashScreen.route) {
                            SplashScreen(onTermine = { estConnecte ->
                                val destination = if (estConnecte) {
                                    Screen.OffreListScreen.route
                                } else {
                                    Screen.ConnexionScreen.route
                                }
                                navController.navigate(destination) {
                                    // Le retour arrière ne doit jamais revenir sur l'écran de démarrage
                                    popUpTo(Screen.SplashScreen.route) { inclusive = true }
                                }
                            })
                        }
                        composable(route = Screen.ConnexionScreen.route) {
                            ConnexionScreen(
                                onConnecte = {
                                    navController.navigate(Screen.OffreListScreen.route) {
                                        // Une fois connectée, le retour arrière ne revient pas à la connexion
                                        popUpTo(Screen.ConnexionScreen.route) { inclusive = true }
                                    }
                                },
                                onCreerCompte = {
                                    navController.navigate(Screen.InscriptionScreen.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onParametresServeur = {
                                    navController.navigate(Screen.ParametresServeurScreen.route) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        // Correctif 04 (debug) : adresse du serveur, recherche et saisie à la main
                        composable(route = Screen.ParametresServeurScreen.route) {
                            ParametresServeurScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.InscriptionScreen.route) {
                            InscriptionScreen(
                                onInscrit = {
                                    navController.navigate(Screen.OffreListScreen.route) {
                                        // Retire Inscription ET Connexion (en dessous) de la pile
                                        popUpTo(Screen.ConnexionScreen.route) { inclusive = true }
                                    }
                                },
                                onRetourConnexion = { navController.popBackStack() }
                            )
                        }
                        composable(route = Screen.OffreListScreen.route) {
                            OffreListScreen(onItemClick = {
                                navController.navigate(Screen.OffreDetailScreen.route + "/${it.id}")
                            })
                        }
                        composable(route = Screen.OffreDetailScreen.route + "/{${Constants.PARAM_OFFRE_ID}}") {
                            OffreDetailScreen(
                                onRetour = { navController.popBackStack() },
                                onVoirCandidatures = { allerAOnglet(navController, Screen.CandidatureListScreen.route) },
                                onRemplirFormulaire = { offreId -> navController.navigate(Screen.AutofillScreen.route + "/$offreId") }
                            )
                        }
                        composable(route = Screen.DossierScreen.route) {
                            DossierScreen(
                                onInfosPersonnelles = { navController.navigate(Screen.InfosPersonnellesScreen.route) },
                                onParcours = { navController.navigate(Screen.ParcoursScreen.route) },
                                onDocuments = { navController.navigate(Screen.DocumentsScreen.route) },
                                onPreferences = { navController.navigate(Screen.PreferencesScreen.route) }
                            )
                        }
                        composable(route = Screen.InfosPersonnellesScreen.route) {
                            InfosPersonnellesScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.ParcoursScreen.route) {
                            ParcoursScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.DocumentsScreen.route) {
                            DocumentsScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.PreferencesScreen.route) {
                            PreferencesScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.CandidatureListScreen.route) {
                            CandidatureListScreen(
                                onOuvrirOffre = { offreId -> navController.navigate(Screen.OffreDetailScreen.route + "/$offreId") },
                                onRemplirFormulaire = { offreId -> navController.navigate(Screen.AutofillScreen.route + "/$offreId") }
                            )
                        }
                        composable(route = Screen.AutofillScreen.route + "/{${Constants.PARAM_OFFRE_ID}}") {
                            AutofillScreen(onRetour = { navController.popBackStack() })
                        }
                        composable(route = Screen.ProfilScreen.route) {
                            ProfilScreen(
                                onDeconnecte = {
                                    navController.navigate(Screen.ConnexionScreen.route) {
                                        // Vide toute la pile : après la déconnexion, aucun écran protégé n'est accessible
                                        popUpTo(navController.graph.id) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                // Correctif 07 : « Domaines suivis : aucun » → choisir ses domaines
                                onChoisirDomaines = {
                                    navController.navigate(Screen.PreferencesScreen.route) { launchSingleTop = true }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    /** Ouvre un onglet du bas : un seul exemplaire de chaque onglet dans la pile, retour arrière vers Offres. */
    private fun allerAOnglet(navController: NavHostController, route: String) {
        navController.navigate(route) {
            popUpTo(Screen.OffreListScreen.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    private companion object {
        /** Écrans accessibles sans session : MainViewModel ne doit pas en faire sortir. */
        val ROUTES_PUBLIQUES = setOf(
            Screen.SplashScreen.route,
            Screen.ConnexionScreen.route,
            Screen.InscriptionScreen.route,
            Screen.ParametresServeurScreen.route
        )
    }
}
