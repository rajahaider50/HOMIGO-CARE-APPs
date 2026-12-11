package pk.homigocare.core.services

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pk.homigocare.core.models.LanguageCode

private val Context.homigoDataStore by preferencesDataStore(name = "homigo_prefs")

class HomigoPrefs(private val context: Context) {
    private val keyLang = stringPreferencesKey("language_code")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")
    private val keyProRegDraft = stringPreferencesKey("pro_reg_draft")

    val languageFlow: Flow<LanguageCode> = context.homigoDataStore.data.map { prefs ->
        LanguageCode.fromString(prefs[keyLang])
    }

    val onboardingDoneFlow: Flow<Boolean> = context.homigoDataStore.data.map { prefs ->
        prefs[keyOnboardingDone] == true
    }

    val proRegistrationDraftFlow: Flow<String?> = context.homigoDataStore.data.map { prefs ->
        prefs[keyProRegDraft]
    }

    suspend fun setLanguage(lang: LanguageCode) {
        context.homigoDataStore.edit { it[keyLang] = lang.code }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.homigoDataStore.edit { it[keyOnboardingDone] = done }
    }

    suspend fun saveProRegistrationDraft(json: String?) {
        context.homigoDataStore.edit { prefs ->
            if (json.isNullOrBlank()) prefs.remove(keyProRegDraft) else prefs[keyProRegDraft] = json
        }
    }
}
