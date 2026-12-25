package com.madixnexus.android.data

import com.madixnexus.android.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// Hot Spot: الربط، سجل الدخول، الإعلانات، وصفحة الدخول
// ---------------------------------------------------------------------

@Serializable
data class HsStats(val total: Int = 0, val accepted: Int = 0, val rejected: Int = 0, val devices: Int = 0)

@Serializable
data class HsReason(val key: String = "", val label: String = "", val n: Int = 0)

/** جهاز MikroTik في صفحة الربط: مجلد الصفحات وآخر نشر لملفات الربط ومفتاحه */
@Serializable
data class HsRouter(
    val id: Long = 0,
    val name: String = "",
    val status: String = "",
    val active: Boolean = true,
    val dir: String = "",
    @SerialName("deployed_at") val deployedAt: String? = null,
    val key: String = "",
)

@Serializable
data class HubSdk(val name: String = "", val url: String = "", val updated: String? = null)

@Serializable
data class HsConfig(val timeout: Int = 8, val fallback: Boolean = false, @SerialName("local_users") val localUsers: Boolean = false)

@Serializable
data class HsSnippets(val login: String = "", val status: String = "", val info: String = "")

@Serializable
data class HsCan(val log: Boolean = false, val ads: Boolean = false, val settings: Boolean = false, val routers: Boolean = false)

@Serializable
data class HotspotHub(
    val panel: String = "",
    @SerialName("panel_ok") val panelOk: Boolean = false,
    val stats: HsStats = HsStats(),
    val reasons: List<HsReason> = emptyList(),
    val routers: List<HsRouter> = emptyList(),
    val sdk: HubSdk = HubSdk(),
    val config: HsConfig = HsConfig(),
    val snippets: HsSnippets = HsSnippets(),
    val can: HsCan = HsCan(),
)

/** محاولة دخول من صفحة Hot Spot أو من جهاز MikroTik */
@Serializable
data class LoginAttempt(
    val id: Long = 0,
    val at: String = "",
    val login: String = "",
    @SerialName("card_id") val cardId: Long? = null,
    @SerialName("card_username") val cardUsername: String? = null,
    @SerialName("subscriber_id") val subscriberId: Long? = null,
    @SerialName("subscriber_name") val subscriberName: String? = null,
    val event: String = "",
    val result: String = "",
    val reason: String? = null,
    @SerialName("reason_label") val reasonLabel: String? = null,
    val hostname: String? = null,
    val mac: String? = null,
    val ip: String? = null,
    val router: String? = null,
    val source: String = "",
)

@Serializable
data class LoginLogPage(
    val items: List<LoginAttempt> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val routers: List<IdName> = emptyList(),
    val reasons: List<KeyLabel> = emptyList(),
)

/** مرشحات سجل الدخول التي يعرضها الخادم */
data class LoginLogExtra(val routers: List<IdName>, val reasons: List<KeyLabel>)

/** إعلان على صفحة الدخول */
@Serializable
data class HsAd(
    val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val advertiser: String = "",
    val image: String? = null,
    val link: String = "",
    val phone: String = "",
    @SerialName("starts_on") val startsOn: String? = null,
    @SerialName("ends_on") val endsOn: String? = null,
    val routers: List<Long> = emptyList(),
    @SerialName("router_names") val routerNames: List<String> = emptyList(),
    val active: Boolean = true,
    val state: String = "",
    @SerialName("state_label") val stateLabel: String = "",
    val views: Int = 0,
    val clicks: Int = 0,
    val sort: Int = 0,
)

/** ظهور الإعلانات على الصفحة الجاهزة وعلى «صفحتي» (null: لا توجد صفحتي) */
@Serializable
data class PageAds(val ready: Boolean = false, val custom: Boolean? = null)

@Serializable
data class AdsCan(val page: Boolean = false)

@Serializable
data class AdsData(
    val items: List<HsAd> = emptyList(),
    val interval: Int = 8,
    @SerialName("page_ads") val pageAds: PageAds = PageAds(),
    val routers: List<IdName> = emptyList(),
    val can: AdsCan = AdsCan(),
)

@Serializable
data class AdForm(val ad: HsAd = HsAd(), val routers: List<IdName> = emptyList())

// صفحة الدخول -----------------------------------------------------------

/** بطاقة فئة في الصفحة الجاهزة: تظهر أو لا، مع شارة ووصف */
@Serializable
data class ReadyCard(
    val id: Long = 0,
    val name: String = "",
    val price: Double = 0.0,
    @SerialName("price_text") val priceText: String = "",
    val color: String = "",
    val time: String = "",
    val validity: String = "",
    val data: String = "",
    val speed: String = "",
    val on: Boolean = true,
    val badge: String = "",
    val desc: String = "",
)

@Serializable
data class ReadyPage(
    val saved: Boolean = false,
    val template: String = "madix",
    val name: String = "",
    val tagline: String = "",
    /** فارغ: لون التصميم */
    val color: String = "",
    /** فارغ: خط التصميم */
    val font: String = "",
    val whatsapp: String = "",
    val phone: String = "",
    val footer: String = "",
    val ticker: String = "",
    @SerialName("show_prices") val showPrices: Boolean = true,
    @SerialName("show_ads") val showAds: Boolean = true,
    @SerialName("logo_plain") val logoPlain: Boolean = false,
    @SerialName("pay_on") val payOn: Boolean = false,
    @SerialName("pay_label") val payLabel: String = "",
    @SerialName("pay_link") val payLink: String = "",
    val logo: String? = null,
    val bg: String? = null,
    @SerialName("pay_icon") val payIcon: String? = null,
    val cards: List<ReadyCard> = emptyList(),
)

@Serializable
data class PageSizes(
    val login: Long = 0,
    val folder: Long = 0,
    @SerialName("login_max") val loginMax: Long = 40_960,
    @SerialName("folder_max") val folderMax: Long = 409_600,
)

/** تصميم جاهز: لونه وخطه وشكل رأسه (hero: رأس ملوّن كبير، band: شريط) */
@Serializable
data class PageTheme(val key: String = "", val label: String = "", val color: String = "", val font: String = "", val layout: String = "hero")

@Serializable
data class CustomDetect(
    val form: Boolean = false,
    val code: Boolean = false,
    val password: Boolean = false,
    val submit: Boolean = false,
    val linked: Boolean = false,
)

@Serializable
data class CustomSelectors(
    val form: String = "",
    val code: String = "",
    val password: String = "",
    val submit: String = "",
    val adsAfter: String = "",
)

/** ملف في مجلد «صفحتي» (id = 0 لصفحة login.html الأصلية) */
@Serializable
data class CustomFile(val id: Long = 0, val path: String = "", val role: String = "", val size: Long = 0, val linked: Boolean? = null)

@Serializable
data class SkippedFile(val path: String = "", val why: String = "")

@Serializable
data class CustomPage(
    val has: Boolean = false,
    val name: String = "",
    val from: String = "",
    val at: String? = null,
    val size: Long = 0,
    val detect: CustomDetect? = null,
    val selectors: CustomSelectors = CustomSelectors(),
    @SerialName("show_ads") val showAds: Boolean = true,
    val files: List<CustomFile> = emptyList(),
    val bytes: Long = 0,
    val missing: List<String> = emptyList(),
    val converted: List<String> = emptyList(),
    val skipped: List<SkippedFile> = emptyList(),
    @SerialName("login_from") val loginFrom: String = "",
    @SerialName("max_files") val maxFiles: Int = 150,
)

/** معاينة ملف من «صفحتي»: page صفحة كاملة، وimage وfont وmedia بمحتواها (data:)، وtext بنصّه (cut: أوله فقط) */
@Serializable
data class PageFileView(
    val path: String = "",
    val kind: String = "",
    val size: Long = 0,
    val html: String = "",
    val mime: String = "",
    val data: String = "",
    val text: String = "",
    val cut: Boolean = false,
)

/** نص صفحة الدخول لتحديد حقولها بالنقر */
@Serializable
data class PageSource(val html: String = "")

/** آخر نشر لصفحة الدخول على جهاز MikroTik */
@Serializable
data class PageRouter(
    val id: Long = 0,
    val name: String = "",
    val status: String = "",
    val active: Boolean = true,
    val mode: String? = null,
    val dir: String = "",
    val state: String? = null,
    @SerialName("state_label") val stateLabel: String? = null,
    val at: String? = null,
    val why: Prose? = null,
)

@Serializable
data class LoginPageData(
    @SerialName("panel_ok") val panelOk: Boolean = true,
    val tab: String = "ready",
    val ready: ReadyPage = ReadyPage(),
    val sizes: PageSizes = PageSizes(),
    val themes: List<PageTheme> = emptyList(),
    val colors: List<String> = emptyList(),
    val fonts: List<KeyLabel> = emptyList(),
    val custom: CustomPage = CustomPage(),
    val routers: List<PageRouter> = emptyList(),
)
