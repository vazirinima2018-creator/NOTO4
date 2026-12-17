package com.nimavaziri.noto.data.preferences
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
private val Context.dataStore by preferencesDataStore(name = "noto_user_preferences")
enum class ThemePreference { SYSTEM, LIGHT, DARK }
data class UserPreferences(
    val languageTag: String = "fa",
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val showPodcastShortcutOnToday: Boolean = false,
    val userFullName: String = "مسافر نوتو",
    val userRoleTitle: String = "برنامه‌ریز روزانه",
    val userCity: String = "تهران",
    val userBioMotto: String = "هر روز یک قدم آرام اما پیوسته.",
    val userAvatarId: String = "forest-mage",
    val userAuraId: String = "forest"
)
class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_tag")
        val THEME = stringPreferencesKey("theme_preference")
        val PIN_PODCAST = booleanPreferencesKey("pin_podcast_shortcut")
        val USER_FULL_NAME = stringPreferencesKey("user_full_name")
        val USER_ROLE = stringPreferencesKey("user_role_title")
        val USER_CITY = stringPreferencesKey("user_city")
        val USER_BIO = stringPreferencesKey("user_bio_motto")
        val USER_AVATAR = stringPreferencesKey("user_avatar_id")
        val USER_AURA = stringPreferencesKey("user_aura_id")
    }
    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val lang = prefs[Keys.LANGUAGE] ?: "fa"
        val theme = runCatching {
            ThemePreference.valueOf(prefs[Keys.THEME] ?: ThemePreference.SYSTEM.name)
        }.getOrDefault(ThemePreference.SYSTEM)
        UserPreferences(
            languageTag = lang,
            theme = theme,
            showPodcastShortcutOnToday = prefs[Keys.PIN_PODCAST] ?: false,
            userFullName = prefs[Keys.USER_FULL_NAME] ?: "مسافر نوتو",
            userRoleTitle = prefs[Keys.USER_ROLE] ?: "برنامه‌ریز روزانه",
            userCity = prefs[Keys.USER_CITY] ?: "تهران",
            userBioMotto = prefs[Keys.USER_BIO] ?: "هر روز یک قدم آرام اما پیوسته.",
            userAvatarId = prefs[Keys.USER_AVATAR] ?: "forest-mage",
            userAuraId = prefs[Keys.USER_AURA] ?: "forest"
        )
    }
    suspend fun setLanguage(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = tag }
    }
    suspend fun setTheme(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }
    suspend fun setPinPodcast(pinned: Boolean) {
        context.dataStore.edit { it[Keys.PIN_PODCAST] = pinned }
    }
    suspend fun updateUserProfile(
        fullName: String,
        roleTitle: String,
        city: String,
        bioMotto: String,
        avatarId: String,
        auraId: String
    ) {
        context.dataStore.edit {
            it[Keys.USER_FULL_NAME] = fullName
            it[Keys.USER_ROLE] = roleTitle
            it[Keys.USER_CITY] = city
            it[Keys.USER_BIO] = bioMotto
            it[Keys.USER_AVATAR] = avatarId
            it[Keys.USER_AURA] = auraId
        }
    }
}
