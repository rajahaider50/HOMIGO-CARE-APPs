package pk.homigocare.core.services

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import pk.homigocare.core.R

/**
 * Centralized Firebase initializer and typed accessors.
 * Guards against missing local `google-services.json` so the app never crashes silently on launch,
 * and always binds Firestore to the verified Spark named database ID.
 */
object HomigoFirebase {
    @Volatile
    private var configuredDatabase: FirebaseFirestore? = null

    fun isConfigured(context: Context): Boolean {
        val apps = FirebaseApp.getApps(context)
        if (apps.isNotEmpty()) return true
        return runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        if (!isConfigured(context)) return null
        return runCatching { FirebaseAuth.getInstance() }
            .onFailure { HomigoConsole.error("FirebaseAuth", it) }
            .getOrNull()
    }

    fun firestoreOrNull(context: Context): FirebaseFirestore? {
        if (!isConfigured(context)) return null
        configuredDatabase?.let { return it }
        return synchronized(this) {
            configuredDatabase?.let { return it }
            runCatching {
                val app = FirebaseApp.getInstance()
                val dbId = context.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(app, dbId)
                db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                HomigoConsole.info("Firestore", "Connected to named Spark DB: $dbId")
                configuredDatabase = db
                db
            }.onFailure {
                HomigoConsole.error("Firestore", it)
            }.getOrNull()
        }
    }

    fun rtdbOrNull(context: Context): FirebaseDatabase? {
        if (!isConfigured(context)) return null
        val url = HomigoConfig.rtdbUrl.trim()
        if (url.isBlank()) return null
        return runCatching {
            FirebaseDatabase.getInstance(FirebaseApp.getInstance(), url)
        }.onFailure {
            HomigoConsole.warn("RTDB", "RTDB unavailable: ${it.message}")
        }.getOrNull()
    }

    fun webClientId(context: Context): String {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return ""
        return runCatching { context.getString(resId).trim() }.getOrDefault("")
    }

    suspend fun requestGoogleIdToken(context: Context): String {
        val activity = context.findActivity()
            ?: error("Unable to resolve host Activity for Google Sign-In.")
        val clientId = webClientId(context)
        if (clientId.isBlank()) {
            error("Google Sign-In requires google-services.json with a Web Client ID (default_web_client_id).")
        }
        val option = GetSignInWithGoogleOption.Builder(clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val credentialManager = CredentialManager.create(activity)
        val result = try {
            credentialManager.getCredential(activity, request)
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            throw IllegalStateException("No Google account available on this device.", e)
        } catch (e: CancellationException) {
            throw e
        }
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        error("Unsupported credential response from Google Identity.")
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun FirebaseAuth.safeIdToken(): String {
    val user = currentUser ?: error("Not signed in")
    return user.getIdToken(false).await().token ?: error("Missing Firebase ID token")
}
