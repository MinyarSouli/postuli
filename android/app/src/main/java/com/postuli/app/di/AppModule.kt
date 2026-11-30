package com.postuli.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.work.WorkManager
import com.postuli.app.BuildConfig
import com.postuli.app.common.Constants
import com.postuli.app.data.data_sources.local.PostuliLocalDB
import com.postuli.app.data.data_sources.local.AdresseServeurStore
import com.postuli.app.data.data_sources.local.OffresConnuesStore
import com.postuli.app.data.data_sources.local.RappelsStore
import com.postuli.app.data.data_sources.local.StockageDocuments
import com.postuli.app.data.data_sources.local.TokenStore
import com.postuli.app.data.data_sources.local.dao.CandidatureDao
import com.postuli.app.data.data_sources.local.dao.DocumentDao
import com.postuli.app.data.data_sources.local.dao.DossierDao
import com.postuli.app.data.data_sources.local.dao.OffreDao
import com.postuli.app.data.data_sources.notification.NotificationsLocales
import com.postuli.app.data.data_sources.notification.ServiceFcm
import com.postuli.app.data.data_sources.ocr.MlKitTextRecognizer
import com.postuli.app.data.data_sources.remote.AuthInterceptor
import com.postuli.app.data.data_sources.remote.DecouverteNsd
import com.postuli.app.data.data_sources.remote.HoteInterceptor
import com.postuli.app.data.data_sources.remote.InterfacesSysteme
import com.postuli.app.data.data_sources.remote.SondeHttp
import com.postuli.app.data.data_sources.remote.EtatReseau
import com.postuli.app.data.data_sources.remote.PostuliApi
import com.postuli.app.data.repositories.AuthRepository
import com.postuli.app.data.repositories.AuthRepositoryImpl
import com.postuli.app.data.repositories.AutofillRepository
import com.postuli.app.data.repositories.AutofillRepositoryImpl
import com.postuli.app.data.repositories.CandidatureRepository
import com.postuli.app.data.repositories.CandidatureRepositoryImpl
import com.postuli.app.data.repositories.DossierRepository
import com.postuli.app.data.repositories.DossierRepositoryImpl
import com.postuli.app.data.repositories.NotificationRepository
import com.postuli.app.data.repositories.NotificationRepositoryImpl
import com.postuli.app.data.repositories.OcrRepository
import com.postuli.app.data.repositories.OcrRepositoryImpl
import com.postuli.app.data.repositories.OffreRepository
import com.postuli.app.data.repositories.OffreRepositoryImpl
import com.postuli.app.data.repositories.ReseauRepository
import com.postuli.app.data.repositories.ReseauRepositoryImpl
import com.postuli.app.data.repositories.ServeurRepository
import com.postuli.app.data.repositories.ServeurRepositoryImpl
import com.postuli.app.data.sync.SynchronisationCandidatures
import com.postuli.app.domain.models.AdresseServeur
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** Recettes de fabrication des objets partagés de l'app (comme AppModule dans Crypto). */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("session") }
        )
    }

    @Provides
    @Singleton
    fun provideTokenStore(dataStore: DataStore<Preferences>): TokenStore {
        return TokenStore(dataStore)
    }

    /**
     * Dernière adresse du serveur (correctif 04), dans un DataStore à part (« serveur ») : la déconnexion efface le
     * DataStore de la session, pas celui-ci.
     */
    @Provides
    @Singleton
    fun provideAdresseServeurStore(@ApplicationContext context: Context): AdresseServeurStore {
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("serveur") })
        val parDefaut = requireNotNull(AdresseServeur.depuisUrl(Constants.BASE_URL)) { "Constants.BASE_URL invalide" }
        return AdresseServeurStore(dataStore, parDefaut)
    }

    /** Recherche du serveur, active seulement en debug ; sonde avec un client OkHttp à part, aux délais courts. */
    @Provides
    @Singleton
    fun provideServeurRepository(@ApplicationContext context: Context, store: AdresseServeurStore): ServeurRepository {
        val clientSonde = OkHttpClient.Builder()
            .connectTimeout(400, TimeUnit.MILLISECONDS)
            .readTimeout(800, TimeUnit.MILLISECONDS)
            .callTimeout(1500, TimeUnit.MILLISECONDS)
            .build()
        return ServeurRepositoryImpl(
            store = store,
            sonde = SondeHttp(clientSonde),
            mdns = DecouverteNsd(context),
            interfaces = InterfacesSysteme(),
            actif = BuildConfig.DEBUG
        )
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        tokenStore: TokenStore,
        adresseServeur: AdresseServeurStore,
        serveurRepository: ServeurRepository
    ): OkHttpClient {
        // BASIC : méthode, URL, code et durée seulement (ni mot de passe ni jeton dans Logcat)
        val journal = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            // En premier : choisit l'adresse du serveur, et la recherche si le serveur ne répond pas (debug)
            .addInterceptor(HoteInterceptor(adresseServeur, BuildConfig.DEBUG) { serveurRepository.rechercher(forcer = false) })
            .addInterceptor(AuthInterceptor(tokenStore))
            .addInterceptor(journal)
            .build()
    }

    @Provides
    @Singleton
    fun providePostuliApi(client: OkHttpClient): PostuliApi {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PostuliApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(
        api: PostuliApi,
        tokenStore: TokenStore,
        dossierRepository: DossierRepository,
        candidatureRepository: CandidatureRepository,
        notificationRepository: NotificationRepository,
        workManager: WorkManager
    ): AuthRepository {
        return AuthRepositoryImpl(api, tokenStore, dossierRepository, candidatureRepository, notificationRepository, workManager)
    }

    @Provides
    @Singleton
    fun provideLocalDB(@ApplicationContext context: Context): PostuliLocalDB {
        return Room.databaseBuilder(context, PostuliLocalDB::class.java, PostuliLocalDB.NOM)
            // Version 1 → 2 : la version 1 ne contenait que le cache des offres, on reconstruit la base
            .fallbackToDestructiveMigrationFrom(1)
            .build()
    }

    @Provides
    @Singleton
    fun provideOffreDao(db: PostuliLocalDB): OffreDao {
        return db.offreDao
    }

    @Provides
    @Singleton
    fun provideDossierDao(db: PostuliLocalDB): DossierDao {
        return db.dossierDao
    }

    @Provides
    @Singleton
    fun provideDocumentDao(db: PostuliLocalDB): DocumentDao {
        return db.documentDao
    }

    @Provides
    @Singleton
    fun provideCandidatureDao(db: PostuliLocalDB): CandidatureDao {
        return db.candidatureDao
    }

    @Provides
    @Singleton
    fun provideCandidatureRepository(
        db: PostuliLocalDB,
        candidatureDao: CandidatureDao,
        offreDao: OffreDao,
        synchronisation: SynchronisationCandidatures,
        tokenStore: TokenStore,
        workManager: WorkManager
    ): CandidatureRepository {
        return CandidatureRepositoryImpl(db, candidatureDao, offreDao, synchronisation, tokenStore, workManager)
    }

    @Provides
    @Singleton
    fun provideNotificationsLocales(@ApplicationContext context: Context): NotificationsLocales {
        return NotificationsLocales(context)
    }

    @Provides
    @Singleton
    fun provideRappelsStore(dataStore: DataStore<Preferences>): RappelsStore {
        return RappelsStore(dataStore)
    }

    @Provides
    @Singleton
    fun provideOffresConnuesStore(dataStore: DataStore<Preferences>): OffresConnuesStore {
        return OffresConnuesStore(dataStore)
    }

    @Provides
    @Singleton
    fun provideServiceFcm(@ApplicationContext context: Context): ServiceFcm {
        return ServiceFcm(context)
    }

    @Provides
    @Singleton
    fun provideNotificationRepository(
        api: PostuliApi,
        serviceFcm: ServiceFcm,
        tokenStore: TokenStore,
        notifications: NotificationsLocales
    ): NotificationRepository {
        return NotificationRepositoryImpl(api, serviceFcm, tokenStore, notifications)
    }

    @Provides
    @Singleton
    fun provideAutofillRepository(
        api: PostuliApi,
        candidatureDao: CandidatureDao,
        synchronisation: SynchronisationCandidatures
    ): AutofillRepository {
        return AutofillRepositoryImpl(api, candidatureDao, synchronisation)
    }

    @Provides
    @Singleton
    fun provideMlKitTextRecognizer(@ApplicationContext context: Context): MlKitTextRecognizer {
        return MlKitTextRecognizer(context)
    }

    @Provides
    @Singleton
    fun provideOcrRepository(lecteur: MlKitTextRecognizer): OcrRepository {
        return OcrRepositoryImpl(lecteur)
    }

    @Provides
    @Singleton
    fun provideStockageDocuments(@ApplicationContext context: Context): StockageDocuments {
        return StockageDocuments(context)
    }

    /** WorkManager utilise la configuration de PostuliApplication (fabrique Hilt pour SyncWorker). */
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideDossierRepository(
        api: PostuliApi,
        db: PostuliLocalDB,
        dossierDao: DossierDao,
        documentDao: DocumentDao,
        stockage: StockageDocuments,
        tokenStore: TokenStore,
        workManager: WorkManager
    ): DossierRepository {
        return DossierRepositoryImpl(api, db, dossierDao, documentDao, stockage, tokenStore, workManager)
    }

    @Provides
    @Singleton
    fun provideOffreRepository(api: PostuliApi, offreDao: OffreDao, offresConnues: OffresConnuesStore): OffreRepository {
        return OffreRepositoryImpl(api, offreDao, offresConnues)
    }

    @Provides
    @Singleton
    fun provideEtatReseau(@ApplicationContext context: Context): EtatReseau {
        return EtatReseau(context)
    }

    @Provides
    @Singleton
    fun provideReseauRepository(etatReseau: EtatReseau): ReseauRepository {
        return ReseauRepositoryImpl(etatReseau)
    }
}
