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

1. **Centralise les offres** de mastère et d'ingénieur, détectées automatiquement sur les sites.
2. **Dossier unique** : rempli une fois, réutilisé pour toutes les candidatures.
3. **Le juge** : calcule l'éligibilité et un score estimé pour chaque offre.
4. **Notifications** : nouvelles offres et rappels avant les dates limites.
5. **Remplissage automatique** des formulaires (semi-automatique sur les vrais sites,
   automatique sur le site de démonstration).
6. **Hors ligne** : l'application fonctionne grâce à un cache local (offline-first).

## Technologies

| Partie | Technologies |
| --- | --- |
| Application Android | Kotlin, Jetpack Compose, Material 3, Hilt, Retrofit, Room, DataStore, WorkManager |
| Backend | Java 17, Spring Boot (Web, Data JPA, Security, Validation, Thymeleaf), JWT, Jsoup, Playwright |
| Base de données | PostgreSQL 18 |
| Tests | JUnit, MockK, Mockito, Spring Boot Test, H2 |

Architecture Android : Clean Architecture + MVVM (couches `data`, `domain`, `ui`).
Architecture backend : Controller → Service → Repository, paquets par fonctionnalité.

## Structure du dépôt

```
postuli/
├── backend/    API REST Spring Boot
├── android/    application Android (Jetpack Compose)
├── README.md
└── .gitignore
```

## Lancer le projet

Le projet est développé par phases ; cette section sera complétée au fur et à mesure.

### Prérequis

- Java 17 ou plus récent
- PostgreSQL 18, avec une base nommée `postuli`
- Android Studio (pour compiler et lancer l'application)

### Backend

Les secrets sont lus dans des variables d'environnement, jamais écrits dans un fichier :

| Variable | Rôle |
| --- | --- |
| `DB_PASSWORD` | Mot de passe de l'utilisateur `postgres` |
| `JWT_SECRET` | Clé de signature des jetons JWT : 64 octets aléatoires encodés en Base64 |
| `ADMIN_PASSWORD` | Mot de passe du compte `admin@postuli.tn`, créé au premier démarrage |

Générer une clé `JWT_SECRET` et l'enregistrer pour l'utilisateur Windows (sans l'afficher) :

```powershell
$octets = New-Object byte[] 64
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($octets)
[Environment]::SetEnvironmentVariable("JWT_SECRET", [Convert]::ToBase64String($octets), "User")
```

Lancer le serveur (dans un terminal ouvert après avoir défini les variables) :

```bash
# Git Bash
cd backend
./mvnw spring-boot:run
```

```powershell
# PowerShell
cd backend
.\mvnw.cmd spring-boot:run
```

L'API est alors disponible sur `http://localhost:8080/api/v1/`.
Vérification : `http://localhost:8080/api/v1/health` doit répondre `{"status":"UP"}`.
Les autres routes demandent un jeton : `POST /api/v1/auth/register` ou `/auth/login`,
puis l'en-tête `Authorization: Bearer <token>`.

Tests (base H2 en mémoire, sans PostgreSQL) : `./mvnw test`.

### Application Android

1. Ouvrir le dossier `android/` dans Android Studio et laisser Gradle se synchroniser.
2. Régler l'adresse du backend (adresse IP du PC sur le même Wi-Fi que le téléphone).
3. Lancer l'application sur un téléphone Android (bouton Run).

En ligne de commande : `cd android` puis `./gradlew assembleDebug` (APK dans `app/build/outputs/apk/debug/`).

## Auteure

Minyar Souli — ISET Kélibia, Développement des Systèmes d'Information.
