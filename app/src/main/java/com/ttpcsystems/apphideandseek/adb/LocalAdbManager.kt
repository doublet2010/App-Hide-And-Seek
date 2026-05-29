package com.ttpcsystems.apphideandseek.adb

import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.utils.KeyUtils
import java.security.PrivateKey
import java.security.cert.Certificate
import java.security.KeyPair

class LocalAdbManager private constructor() : AbsAdbConnectionManager() {
    private val keyPair: KeyPair by lazy {
        KeyUtils.generateKeyPair(2048)
    }

    private val certificate: Certificate by lazy {
        KeyUtils.generateCertificate(keyPair, "CN=App-Hide-And-Seek", 365 * 10)
    }

    override fun getPrivateKey(): PrivateKey = keyPair.private

    override fun getCertificate(): Certificate = certificate

    override fun getDeviceName(): String = "App-Hide-And-Seek-${Build.MODEL}"

    companion object {
        @Volatile
        private var instance: LocalAdbManager? = null
        
        fun getInstance(): LocalAdbManager {
            return instance ?: synchronized(this) {
                instance ?: LocalAdbManager().also { instance = it }
            }
        }
    }
}
