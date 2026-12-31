package com.madixnexus.android.core.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.madixnexus.android.BuildConfig
import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.Fmt
import com.madixnexus.android.core.push.PushPrefs
import com.madixnexus.android.data.Info
import com.madixnexus.android.data.NetworkInfo
import com.madixnexus.android.data.UserInfo
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

internal val Context.prefs: DataStore<Preferences> by preferencesDataStore("madix")

enum class ThemeMode { System, Light, Dark, Black }

/** شكل قائمة الأقسام: قائمة جانبية أو صفحة عناصر ("المزيد") */
enum class MenuStyle { Drawer, Grid }

/** بيانات الدخول بالبصمة على هذا الجهاز */
@Serializable
data class BioRecord(
    val deviceId: Long,
    val sealedToken: String,
    val server: String,
    val tenant: String? = null,
    val username: String,
    val name: String,
    val network: String = "",
)

data class Session(
    val loaded: Boolean = false,
    val server: String = BuildConfig.SERVER_URL,
    val tenant: String? = null,
    val token: String? = null,
    val user: UserInfo? = null,
    val network: NetworkInfo? = null,
    val features: Set<String> = emptySet(),
    val api: Int = 0,
    val theme: ThemeMode = ThemeMode.Light,
    /** التصميم المختار من مكتبة التصاميم، ومفتاح تصميم الوضع الداكن إن اختير له غيره */
    val design: String = "",
    val designNight: String? = null,
    val designFav: Set<String> = emptySet(),
    /** تصاميم رآها المستخدم في المكتبة: ما عداها يُعلَّم جديداً */
    val designSeen: Set<String> = emptySet(),
    val menu: MenuStyle = MenuStyle.Drawer,
    /** زر القائمة الجانبية أعلى الصفحات الرئيسية أيضاً، لا في الشريط السفلي وحده */
    val menuButton: Boolean = false,
    /** بطاقات الشاشة الرئيسية تشفّ عن خلفية الهاتف */
    val widgetClear: Boolean = true,
    /** أقسام القائمة الجانبية المفتوحة على صفحاتها */
    val menuOpen: Set<String> = emptySet(),
    /** اختصارات النواة بترتيبها كما اختارها المستخدم؛ فارغة: الافتراضية */
    val quick: List<String> = emptyList(),
    /** خلفية الخريطة: صور القمر الصناعي بدل الخريطة، وإظهار أسماء الأجهزة والمواقع عليها */
    val mapSatellite: Boolean = false,
    val mapLabels: Boolean = true,
    /** طبقات الخريطة المخفية */
    val mapHidden: Set<String> = emptySet(),
    /** صوت التنبيهات الجديدة في غرفة التحكم */
    val controlSound: Boolean = false,
    val bio: BioRecord? = null,
    val lastUsername: String = "",
    /** «تذكّرني» في شاشة الدخول: دونه يبقى رمز الدخول في الذاكرة فقط وينتهي بإغلاق التطبيق */
    val remember: Boolean = true,
    /** لغة شاشة الدخول وحدها: ar أو en */
    val loginLang: String = "ar",
    /** داكنه الأسود: يعود إليه من الفاتح بلمسة */
    val black: Boolean = false,
    /** أول فتح بعد التثبيت: الصفحات التعريفية قبل تسجيل الدخول */
    val intro: Boolean = false,
    /** الإشعارات على هذا الهاتف */
    val push: PushPrefs = PushPrefs(),
) {
    val signedIn: Boolean get() = token != null && user != null
    fun can(vararg perms: String): Boolean {
        val u = user ?: return false
        return u.isOwner || perms.any { it in u.permissions }
    }
    fun has(feature: String): Boolean = feature in features
}

class SessionStore(private val context: Context, private val vault: Vault) {
    private val _state = MutableStateFlow(Session())
    val state: StateFlow<Session> = _state
    val current: Session get() = _state.value

    suspend fun load() {
        moveOldServer()
        val p = context.prefs.data.first()
        val token = p[K.token]?.let { vault.open(it) }
        _state.value = Session(
            loaded = true,
            server = p[K.server]?.takeIf { it.isNotBlank() } ?: BuildConfig.SERVER_URL,
            tenant = p[K.tenant]?.takeIf { it.isNotBlank() },
            token = token,
            user = p[K.user]?.let { runCatching { AppJson.decodeFromString(UserInfo.serializer(), it) }.getOrNull() },
            network = p[K.network]?.let { runCatching { AppJson.decodeFromString(NetworkInfo.serializer(), it) }.getOrNull() },
            features = p[K.features]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            api = p[K.api]?.toIntOrNull() ?: 0,
            theme = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.Light,
            design = p[K.design].orEmpty(),
            designNight = p[K.designNight]?.takeIf { it.isNotBlank() },
            designFav = p[K.designFav].orEmpty().split(',').filter { it.isNotEmpty() }.toSet(),
            designSeen = p[K.designSeen].orEmpty().split(',').filter { it.isNotEmpty() }.toSet(),
            menu = p[K.menu]?.let { runCatching { MenuStyle.valueOf(it) }.getOrNull() } ?: MenuStyle.Drawer,
            menuButton = p[K.menuButton] == "1",
            widgetClear = p[K.widgetClear] != "0",
            menuOpen = p[K.menuOpen]?.split('\n')?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
            quick = p[K.quick].orEmpty().split('\n').filter { it.isNotBlank() },
            mapSatellite = p[K.mapBase] == "satellite",
            mapLabels = p[K.mapLabels] != "0",
            mapHidden = p[K.mapHidden].orEmpty().split(',').filter { it.isNotEmpty() }.toSet(),
            controlSound = p[K.controlSound] == "1",
            bio = p[K.bio]?.let { runCatching { AppJson.decodeFromString(BioRecord.serializer(), it) }.getOrNull() }?.takeIf { vault.bioReady() },
            lastUsername = p[K.lastUsername] ?: "",
            remember = p[K.remember] != "0",
            loginLang = if (p[K.loginLang] == "en") "en" else "ar",
            // لا شيء محفوظ بعد: من حدّث التطبيق من إصدار سابق استعمله، فلا تظهر له
            intro = p.asMap().isEmpty(),
            push = p[K.push]?.let { runCatching { AppJson.decodeFromString(PushPrefs.serializer(), it) }.getOrNull() } ?: PushPrefs(),
            black = p[K.black]?.let { it == "1" } ?: (p[K.theme] == ThemeMode.Black.name),
        )
        followZone(current.network)
    }

    /**
     * خارج خيط الواجهة: DataStore يكتب بسياق من يطلب، فطلب من خيط الواجهة كان يوقف كل كتابة بعده ما دامت الواجهة مشغولة.
     * واحداً بعد واحد: تغييران متتاليان يُحفظان بترتيبهما.
     */
    private val writes = Dispatchers.IO.limitedParallelism(1)

    /** لما يُبنى على قيمته السابقة: ضغطتان سريعتان لا تمحو إحداهما الأخرى */
    private val turn = Mutex()

    private suspend fun edit(block: (MutablePreferences) -> Unit) = withContext(writes) {
        val _ = context.prefs.edit { block(it) }
    }

    /**
     * الخادم المدمج في 3.0.0 صار `BuildConfig.SERVER_URL` منذ 3.0.1: الجلسة وبيانات البصمة المحفوظة عليه تنتقل إليه
     * مرة واحدة عند أول تشغيل بعد التحديث. الخادم الذي اختير يدوياً يبقى كما هو.
     */
    private suspend fun moveOldServer() {
        fun old(url: String?) = url != null && url.trimEnd('/').equals(OLD_SERVER, ignoreCase = true)
        val p = context.prefs.data.first()
        val bio = p[K.bio]?.let { runCatching { AppJson.decodeFromString(BioRecord.serializer(), it) }.getOrNull() }
        if (!old(p[K.server]) && !old(bio?.server)) return
        edit {
            if (old(it[K.server])) it[K.server] = BuildConfig.SERVER_URL
            if (bio != null && old(bio.server)) it[K.bio] = AppJson.encodeToString(BioRecord.serializer(), bio.copy(server = BuildConfig.SERVER_URL))
        }
    }

    /** أوقات الخادم بتوقيت الشبكة: تُقاس عليه في كل الشاشات */
    private fun followZone(n: NetworkInfo?) {
        Fmt.zone = n?.tz?.takeIf { it in -64_800..64_800 }?.let { ZoneOffset.ofTotalSeconds(it) }
    }

    suspend fun signIn(server: String, tenant: String?, token: String, user: UserInfo, network: NetworkInfo, username: String, remember: Boolean = current.remember, info: Info? = null) {
        edit {
            it[K.server] = server
            it[K.tenant] = tenant ?: ""
            if (remember) it[K.token] = vault.seal(token) else it.remove(K.token)
            it[K.remember] = if (remember) "1" else "0"
            it[K.user] = AppJson.encodeToString(UserInfo.serializer(), user)
            it[K.network] = AppJson.encodeToString(NetworkInfo.serializer(), network)
            it[K.lastUsername] = username
            if (info != null) {
                it[K.api] = info.api.toString()
                it[K.features] = info.features.joinToString(",")
            }
        }
        followZone(network)
        _state.update {
            it.copy(
                server = server, tenant = tenant, token = token, user = user, network = network, lastUsername = username, remember = remember,
                api = info?.api ?: it.api, features = info?.features?.toSet() ?: it.features,
            )
        }
    }

    suspend fun updateToken(token: String) {
        if (current.remember) edit { it[K.token] = vault.seal(token) }
        _state.update { it.copy(token = token) }
    }

    suspend fun updateIdentity(user: UserInfo, network: NetworkInfo) {
        edit {
            it[K.user] = AppJson.encodeToString(UserInfo.serializer(), user)
            it[K.network] = AppJson.encodeToString(NetworkInfo.serializer(), network)
        }
        followZone(network)
        _state.update { it.copy(user = user, network = network) }
    }

    suspend fun updateFeatures(api: Int, features: Set<String>) {
        edit {
            it[K.api] = api.toString()
            it[K.features] = features.joinToString(",")
        }
        _state.update { it.copy(api = api, features = features) }
    }

    suspend fun signOut() {
        edit {
            it.remove(K.token)
            it.remove(K.user)
            it.remove(K.features)
        }
        _state.update { it.copy(token = null, user = null, features = emptySet()) }
    }

    suspend fun setServer(url: String) {
        edit {
            it[K.server] = url
            it[K.tenant] = ""
        }
        _state.update { it.copy(server = url, tenant = null) }
    }

    suspend fun setLoginLang(lang: String) {
        val v = if (lang == "en") "en" else "ar"
        edit { it[K.loginLang] = v }
        _state.update { it.copy(loginLang = v) }
    }

    /** ظهرت الصفحات التعريفية: لا تعود في فتح آخر ولو أُغلق التطبيق قبل آخرها */
    suspend fun introShown() = edit { it[K.intro] = "1" }

    /** انتهت أو تخطاها */
    suspend fun introDone() {
        introShown()
        _state.update { it.copy(intro = false) }
    }

    suspend fun setTheme(mode: ThemeMode) {
        val black = if (mode == ThemeMode.Light || mode == ThemeMode.System) current.black else mode == ThemeMode.Black
        edit {
            it[K.theme] = mode.name
            it[K.black] = if (black) "1" else "0"
        }
        _state.update { it.copy(theme = mode, black = black) }
    }

    /** [night] تصميم الوضع الداكن إن اختلف عن [day] */
    suspend fun setDesigns(day: String, night: String?) {
        val other = night?.takeIf { it != day }
        edit {
            it[K.design] = day
            it[K.designNight] = other.orEmpty()
        }
        _state.update { it.copy(design = day, designNight = other) }
    }

    suspend fun setDesignFav(key: String, on: Boolean) = turn.withLock {
        val next = current.designFav.let { if (on) it + key else it - key }
        edit { it[K.designFav] = next.joinToString(",") }
        _state.update { it.copy(designFav = next) }
    }

    suspend fun setDesignSeen(key: String) = turn.withLock {
        if (key in current.designSeen) return@withLock
        val next = current.designSeen + key
        edit { it[K.designSeen] = next.joinToString(",") }
        _state.update { it.copy(designSeen = next) }
    }

    suspend fun setMenu(style: MenuStyle) {
        edit { it[K.menu] = style.name }
        _state.update { it.copy(menu = style) }
    }

    suspend fun setMenuButton(on: Boolean) {
        edit { it[K.menuButton] = if (on) "1" else "0" }
        _state.update { it.copy(menuButton = on) }
    }

    suspend fun setWidgetClear(on: Boolean) {
        edit { it[K.widgetClear] = if (on) "1" else "0" }
        _state.update { it.copy(widgetClear = on) }
    }

    suspend fun setMenuOpen(groups: Set<String>) {
        edit { it[K.menuOpen] = groups.joinToString("\n") }
        _state.update { it.copy(menuOpen = groups) }
    }

    suspend fun setQuick(names: List<String>) {
        edit { it[K.quick] = names.joinToString("\n") }
        _state.update { it.copy(quick = names) }
    }

    suspend fun setMapSatellite(on: Boolean) {
        edit { it[K.mapBase] = if (on) "satellite" else "street" }
        _state.update { it.copy(mapSatellite = on) }
    }

    suspend fun setMapHidden(layers: Set<String>) {
        edit { it[K.mapHidden] = layers.joinToString(",") }
        _state.update { it.copy(mapHidden = layers) }
    }

    suspend fun setMapLabels(on: Boolean) {
        edit { it[K.mapLabels] = if (on) "1" else "0" }
        _state.update { it.copy(mapLabels = on) }
    }

    suspend fun setControlSound(on: Boolean) {
        edit { it[K.controlSound] = if (on) "1" else "0" }
        _state.update { it.copy(controlSound = on) }
    }

    suspend fun setPush(change: (PushPrefs) -> PushPrefs) = turn.withLock {
        val next = change(current.push)
        edit {
            it[K.push] = AppJson.encodeToString(PushPrefs.serializer(), next)
            // من فعّلها من جديد يبدأ من الآن، ولا يصله ما حدث وهي متوقفة
            if (next.on && !current.push.on) it.remove(K.pushCursor)
        }
        _state.update { it.copy(push = next) }
    }

    /** آخر ما وصل هذا الهاتف من إشعارات الحساب [owner]، أو null إن لم يبدأ */
    suspend fun pushCursor(owner: String): String? =
        context.prefs.data.first()[K.pushCursor]?.takeIf { it.substringBefore('\n') == owner }?.substringAfter('\n')

    suspend fun setPushCursor(owner: String, cursor: String) = edit { it[K.pushCursor] = "$owner\n$cursor" }

    suspend fun setBio(record: BioRecord?) {
        edit {
            if (record == null) it.remove(K.bio) else it[K.bio] = AppJson.encodeToString(BioRecord.serializer(), record)
        }
        _state.update { it.copy(bio = record) }
    }

    private companion object {
        /** الخادم المدمج في الإصدار 3.0.0 */
        const val OLD_SERVER = "https://madix.kozow.com/NEXUS"
    }

    private object K {
        val server = stringPreferencesKey("server")
        val tenant = stringPreferencesKey("tenant")
        val token = stringPreferencesKey("token")
        val user = stringPreferencesKey("user")
        val network = stringPreferencesKey("network")
        val features = stringPreferencesKey("features")
        val api = stringPreferencesKey("api")
        val theme = stringPreferencesKey("theme")
        val design = stringPreferencesKey("design")
        val designNight = stringPreferencesKey("design_night")
        val designFav = stringPreferencesKey("design_fav")
        val designSeen = stringPreferencesKey("design_seen")
        val menu = stringPreferencesKey("menu")
        val menuButton = stringPreferencesKey("menu_button")
        val widgetClear = stringPreferencesKey("widget_clear")
        val menuOpen = stringPreferencesKey("menu_open")
        val quick = stringPreferencesKey("quick")
        val mapBase = stringPreferencesKey("map_base")
        val mapLabels = stringPreferencesKey("map_labels")
        val mapHidden = stringPreferencesKey("map_hidden")
        val controlSound = stringPreferencesKey("control_sound")
        val push = stringPreferencesKey("push")
        val pushCursor = stringPreferencesKey("push_cursor")
        val bio = stringPreferencesKey("bio")
        val lastUsername = stringPreferencesKey("last_username")
        val remember = stringPreferencesKey("remember")
        val loginLang = stringPreferencesKey("login_lang")
        val intro = stringPreferencesKey("intro")
        val black = stringPreferencesKey("theme_black")
    }
}
