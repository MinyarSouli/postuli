package com.postuli.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Point de départ de l'application : Hilt y crée le conteneur de dépendances (comme CoinApplication dans Crypto). */
@HiltAndroidApp
class PostuliApplication : Application()
