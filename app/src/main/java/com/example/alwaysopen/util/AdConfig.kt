package com.example.alwaysopen.util

object AdConfig {
    /**
     * PRO VERSION FLAG
     * Set to 'true' in this branch to disable all ads and badges.
     */
    const val IS_PRO_VERSION = true

    /**
     * CAMBIA A 'false' SOLO CUANDO SUBAS LA APP A LA PLAY STORE.
     * Mientras programes, déjalo en 'true' para evitar baneos de Google.
     */
    const val USE_TEST_ADS = false 

    // IDS DE PRUEBA OFICIALES DE GOOGLE (Seguros para desarrollo)
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"

    /**
     * PEGA AQUÍ TUS NUEVOS IDS DE ADMOB PARA ALWAYSOPEN
     * No uses los de Motoride para evitar bloqueos de cuenta.
     */
    private const val NEW_REAL_BANNER_ID = "ca-app-pub-5571734787623954/4509755488"
    private const val NEW_REAL_INTERSTITIAL_ID = "ca-app-pub-5571734787623954/7337274973"

    val BANNER_ID: String
        get() = if (USE_TEST_ADS) TEST_BANNER_ID else NEW_REAL_BANNER_ID

    val INTERSTITIAL_ID: String
        get() = if (USE_TEST_ADS) TEST_INTERSTITIAL_ID else NEW_REAL_INTERSTITIAL_ID
}

