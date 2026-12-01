<p align="center">
  <img src="android/app/src/main/res/drawable-nodpi/postuli_logo.png" alt="Logo Postuli" width="120">
</p>

# Postuli

> Un seul dossier, toutes tes candidatures.

Postuli aide les diplômés de licence à trouver les offres de **mastère** et de **cycle ingénieur**,
à vérifier leur **éligibilité** et à **postuler avec un dossier unique**.

Projet académique individuel réalisé par **Minyar Souli** (DSI, ISET Kélibia).

---

## Le problème

- Les appels à candidature sont dispersés sur des dizaines de sites d'établissements.
- L'étudiant ressaisit les mêmes informations et les mêmes PDF pour chaque candidature.
- Il ne sait pas s'il est éligible ni comment se situe son score.
- Il rate des dates limites faute de suivi.

## Ce que fait Postuli

| Fonction | Détail |
| --- | --- |
| **Offres centralisées** | Liste filtrable (domaine, type, ville, ouvertes) et détail de chaque offre ; un **surveillant** visite les sites des établissements : un appel complet est publié tout de suite, sinon il est proposé à l'administrateur. |
| **Dossier unique** | Informations personnelles, parcours, pièces (PDF, photo), préférences ; indicateur de complétude ; moyennes pré-remplies en scannant le relevé de notes (lecture du texte sur le téléphone, vérifiée avant tout enregistrement). |
| **Le juge** | Éligibilité (Éligible, Non éligible avec la raison, Pièces manquantes, À compléter), score selon la formule de l'offre, chances (seulement si le seuil de l'année précédente est connu), classement par score. Calculé sur le téléphone, donc aussi hors ligne. |
| **Candidatures** | Postuler en un clic ou en groupe ; suivi des statuts (À envoyer, Envoyée confirmée ou déclarée, En étude, Acceptée, Refusée, Liste d'attente) ; avertissement avant la date limite. |
| **Notifications** | Nouvelles offres conformes aux préférences, rappels J−3 et J−1, envoi confirmé (FCM, et notifications locales qui marchent sans réseau). |
| **Remplissage** | Le formulaire officiel s'ouvre dans l'app, pré-rempli depuis le dossier ; l'étudiante vérifie et envoie. Sur le site de démonstration **uniquement**, « Postuler » envoie tout seul la candidature quand l'étudiante est éligible. |
| **Hors ligne** | Tout est lu dans une base locale (Room) ; les modifications partent toutes seules au retour du réseau (WorkManager). |

## Technologies

| Partie | Technologies |
| --- | --- |
| Application Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt, Retrofit + OkHttp, Room, DataStore, WorkManager, WebView, Firebase Cloud Messaging, ML Kit Text Recognition (sur l'appareil) |
| Backend | Java 17, Spring Boot (Web, Data JPA, Security, Validation, Thymeleaf), JWT (jjwt), Jsoup, Firebase Admin SDK, Maven |
| Base de données | PostgreSQL 18 (H2 en mémoire pour les tests) |
| Tests | JUnit, MockK (Android) ; JUnit 5, Spring Boot Test, MockMvc, H2 (backend) |

## Architecture

**Android : Clean Architecture + MVVM**, avec trois couches.

- **`data`** :
  - sources de données : `remote` (API REST), `local` (Room, DataStore, fichiers), `notification` ;
  - synchronisation : `sync` (WorkManager) ;
  - `repositories`.
- **`domain`** : modèles et use cases. Le juge est fait de fonctions pures, testées.
- **`ui`** : un dossier par écran, avec `state_holder` (état et ViewModel) et `ui_elements` (composables).

L'écran lit toujours la base Room. Le repository la rafraîchit depuis l'API : au-delà de 6 h, ou quand on tire la
liste vers le bas. Les écritures faites hors ligne sont mises en file d'attente puis envoyées par `SyncWorker`.

**Backend : Controller → Service → Repository**, avec des paquets par fonctionnalité :
`auth`, `etudiant`, `dossier`, `offre`, `candidature`, `surveillance`, `notification`, `autofill`, `demosite`,
`config` et `common`. Les règles appliquées partout :
- une entité JPA n'est jamais renvoyée telle quelle : on renvoie toujours un DTO ;
- les entrées sont validées avec `@Valid` ;
- les erreurs ont toutes le même format : `{status, code, message, timestamp}`.

```
postuli/
├── backend/    API REST Spring Boot + faux site « ISET Démo » (Thymeleaf)
├── android/    application Android (Jetpack Compose)
├── README.md
└── .gitignore
```

## Installation

### Prérequis

- Java 17 ou plus récent (le JDK fourni avec Android Studio convient)
- PostgreSQL 18, avec une base nommée `postuli`
- Android Studio, et un téléphone Android 8.0 ou plus récent sur le même Wi-Fi que le PC

### Variables d'environnement du backend

Les secrets sont lus dans des variables d'environnement, jamais écrits dans un fichier :

| Variable | Obligatoire | Rôle |
| --- | --- | --- |
| `DB_PASSWORD` | oui | Mot de passe de l'utilisateur `postgres` |
| `JWT_SECRET` | oui | Clé de signature des jetons JWT : 64 octets aléatoires encodés en Base64 |
| `ADMIN_PASSWORD` | oui | Mot de passe du compte `admin@postuli.tn`, créé au premier démarrage |
| `FIREBASE_CREDENTIALS` | non | Chemin du fichier JSON de la clé du compte de service Firebase ; sans lui, les notifications push sont seulement écrites dans le journal |

Générer une clé `JWT_SECRET` et l'enregistrer pour l'utilisateur Windows (sans l'afficher) :

```powershell
$octets = New-Object byte[] 64
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($octets)
[Environment]::SetEnvironmentVariable("JWT_SECRET", [Convert]::ToBase64String($octets), "User")
```

### Lancer le backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- API : `http://localhost:8080/api/v1/`. Vérification : `http://localhost:8080/api/v1/health` répond `{"status":"UP"}`.
- Site de démonstration : `http://localhost:8080/demo`.
- Avec le profil `dev` (par défaut), un jeu de données **fictif** est chargé au premier démarrage : établissements,
  offres, appels du faux site et correspondances de ses formulaires.
- Le surveillant visite les sites toutes les 15 minutes ; une publication sur `/demo/admin` est lue tout de suite.
- Au démarrage, le serveur s'annonce sur le réseau local (mDNS, service `_postuli._tcp`) ; le journal affiche
  « Serveur annoncé sur 192.168.x.x:8080 ». `GET /api/ping` (sans jeton) répond `{"app":"postuli"}`.
- L'envoi automatique au site de démonstration se fait par simples requêtes HTTP (Jsoup) : aucun navigateur à installer.

Tests (base H2 en mémoire, sans PostgreSQL) : `.\mvnw.cmd test`.

### Lancer l'application Android

1. Ouvrir le dossier `android/` dans Android Studio et laisser Gradle se synchroniser.
2. Rien à configurer pour l'adresse du PC : en debug, l'application la trouve toute seule (annonce mDNS du
   backend, puis recherche sur le Wi-Fi ou le partage de connexion du téléphone) et la retient. En secours, écran
   de connexion → **Paramètres serveur** : saisir l'adresse, ou `127.0.0.1:8080` avec un câble USB après
   `adb reverse tcp:8080 tcp:8080`. La version release n'utilise que `BASE_URL` (`common/Constants.kt`) et
   n'autorise pas le HTTP en clair.
3. Ouvrir le port 8080 dans le pare-feu Windows (profil réseau « Privé ») :
   ```powershell
   New-NetFirewallRule -DisplayName "Postuli 8080" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -Profile Private
   ```
   Cette commande se lance dans PowerShell en administrateur.
4. Lancer l'application sur le téléphone (bouton Run).
5. Facultatif, pour les notifications push : copier `google-services.json` (console Firebase, paquet `com.postuli.app`)
   dans `android/app/`. Ce fichier n'est jamais commité. Sans lui, l'application fonctionne avec des notifications
   locales.

En ligne de commande :
- `cd android` puis `./gradlew assembleDebug` (l'APK est dans `app/build/outputs/apk/debug/`) ;
- tests : `./gradlew testDebugUnitTest`.

## Démonstration

Aucune étape dans Postman :

1. Se connecter dans l'application ; le dossier est complet, avec au moins un domaine dans ses préférences (ex. « informatique »).
2. Publier un nouvel appel sur `http://localhost:8080/demo/admin`, avec sa ville (gouvernorat), son domaine, ses
   conditions, ses pièces et sa formule (valeurs fictives proposées par défaut).
3. Le surveillant lit tout de suite la page des appels et publie l'offre (site de démonstration).
4. Dans les 30 secondes (application ouverte), une notification « Nouvelle offre pour toi » arrive ; l'application
   affiche l'offre avec son éligibilité, son score et les chances. Profil → **Vérifier maintenant** pour ne pas attendre.
5. **Postuler avec mon dossier** : si le juge dit « Éligible », le serveur envoie lui-même le formulaire du faux site ;
   le statut passe à « Envoyée · confirmée » et la candidature apparaît sur `/demo/admin`. Sinon la candidature reste
   « À envoyer » et l'application explique pourquoi (pièce manquante, dossier incomplet ; « Postuler » est désactivé
   pour une offre « Non éligible »).
6. Sur `/demo/admin`, l'établissement **accepte** la candidature : la page Résultats du faux site est lue tout de
   suite, la candidature passe à « Acceptée » et l'application affiche « 🎉 Candidature acceptée – … ».
7. Mode avion : les données restent visibles. Une modification du dossier est envoyée au retour du réseau.

## Limites assumées

- Pas d'envoi automatique sur les vrais sites (captcha, comptes, frais, responsabilité de l'étudiante) : seulement
  le pré-remplissage.
- Les formules de score et les seuils doivent être saisis à partir des appels officiels ; l'estimation reste
  indicative.
- La lecture des sites dépend de leur structure et doit être adaptée s'ils changent.
- Toutes les données fournies avec le projet (établissements, offres, appels) sont fictives.

## Auteure

Minyar Souli — ISET Kélibia, Développement des Systèmes d'Information.
