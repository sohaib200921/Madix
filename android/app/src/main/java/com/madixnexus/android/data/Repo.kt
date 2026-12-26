package com.madixnexus.android.data

import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.field.Visit
import com.madixnexus.android.core.net.ApiClient
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.net.Download
import com.madixnexus.android.core.net.Endpoint
import com.madixnexus.android.core.net.Upload
import com.madixnexus.android.core.net.formFields
import com.madixnexus.android.core.push.PushInbox
import com.madixnexus.android.core.push.PushOpen
import com.madixnexus.android.core.push.PushPrefs
import com.madixnexus.android.core.str
import com.madixnexus.android.ui.widget.WidgetData
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer

/** نتيجة إجراء: رسالة الخادم، ورمز التراجع إن وُجد، ومسار الصفحة التالية */
data class ActionResult(val message: String?, val undo: String?, val redirect: String?, val raw: JsonObject) {
    /** رقم العنصر الجديد من مسار التحويل (مثل /outages/12) */
    val newId: Long? get() = redirect?.substringAfterLast('/')?.toLongOrNull()
    /** رقم العملية الجارية إن حوّل الخادم إليها */
    val jobId: Long? get() = redirect?.let { Regex("/jobs/(\\d+)").find(it)?.groupValues?.get(1)?.toLongOrNull() }
}

class Repo(private val api: ApiClient) {

    private suspend fun <T> load(s: KSerializer<T>, path: String, query: Map<String, Any?> = emptyMap()): T = api.get(s, path, query)
    private suspend inline fun <reified T> get(path: String, query: Map<String, Any?> = emptyMap()): T = load(serializer<T>(), path, query)

    /** long: أمر يطول على الخادم فينتظره التطبيق دقائق */
    suspend fun act(path: String, body: Map<String, Any?> = emptyMap(), long: Boolean = false): ActionResult {
        val r = api.post(path, body, long = long)
        return ActionResult(r.str("message"), r.str("undo"), r.str("redirect"), r)
    }

    /** أمر بملفات مرفقة (multipart) بالحقول نفسها التي يرسلها act */
    suspend fun send(path: String, body: Map<String, Any?>, files: List<Upload>, long: Boolean = false): ActionResult {
        val r = api.upload(path, formFields(body), files, long)
        return ActionResult(r.str("message"), r.str("undo"), r.str("redirect"), r)
    }

    // الدخول والهوية -------------------------------------------------
    suspend fun info(override: Endpoint? = null, root: Boolean = false): Info =
        AppJson.decodeFromJsonElement(Info.serializer(), api.get("info", root = root, override = override))

    suspend fun login(endpoint: Endpoint, body: Map<String, Any?>): JsonObject = api.post("login", body, root = true, override = endpoint)
    suspend fun biometricLogin(endpoint: Endpoint, body: Map<String, Any?>): LoginResult =
        AppJson.decodeFromJsonElement(LoginResult.serializer(), api.post("login/biometric", body, override = endpoint))
    suspend fun biometricEnroll(password: String, device: String): JsonObject = api.post("biometric/enroll", mapOf("password" to password, "device" to device, "platform" to "android"))
    suspend fun biometricRevoke(deviceId: Long) = act("biometric/revoke", mapOf("device_id" to deviceId))
    /** مفتاح مرور: طلب الدخول به من جذر الخادم، وإنشاؤه وحفظه وحذفه من حساب الموظف */
    suspend fun passkeyRequest(endpoint: Endpoint): JsonObject = api.post("passkey/request", root = true, override = endpoint)
    suspend fun passkeyLogin(endpoint: Endpoint, body: Map<String, Any?>): LoginResult =
        AppJson.decodeFromJsonElement(LoginResult.serializer(), api.post("passkey/login", body, root = true, override = endpoint))
    suspend fun passkeyOptions(password: String): JsonObject = api.post("account/passkeys/options", mapOf("password" to password))
    suspend fun passkeyStore(flow: String?, credential: JsonElement, device: String) = act("account/passkeys", mapOf("flow" to flow, "credential" to credential, "device" to device))
    suspend fun passkeyDelete(id: Long) = act("account/passkeys/$id/delete")
    /** استعادة كلمة المرور بلا جلسة: null تبدأ، ثم resend وverify وpassword */
    suspend fun forgot(endpoint: Endpoint, body: Map<String, Any?>, step: String? = null): CodeStep =
        AppJson.decodeFromJsonElement(CodeStep.serializer(), api.post(if (step == null) "forgot" else "forgot/$step", body, root = true, override = endpoint))
    suspend fun logout() = runCatching { api.post("logout") }
    suspend fun me(): Me = get("me")
    suspend fun account(): Account = get("account")
    suspend fun accountUpdate(body: Map<String, Any?>) = act("account", body)
    /** تغيير رقم الهاتف أو البريد برموز التحقق: null تبدأ، ثم verify وresend */
    suspend fun contact(body: Map<String, Any?>, step: String? = null): CodeStep =
        AppJson.decodeFromJsonElement(CodeStep.serializer(), api.post(if (step == null) "account/contact" else "account/contact/$step", body))
    suspend fun revokeSession(id: Long) = act("account/sessions/$id/revoke")
    suspend fun revokeTrusted(id: Long) = act("account/trusted/$id/revoke")
    /** رمز ربط الحساب ببوت تيليجرام: code وseconds */
    suspend fun accountTelegramCode(): JsonObject = api.post("account/telegram/code")
    suspend fun accountTelegramUnlink() = act("account/telegram/unlink")
    suspend fun networks(): NetworksList = get("networks")
    suspend fun switchNetwork(id: Long, code: String? = null): LoginResult =
        AppJson.decodeFromJsonElement(LoginResult.serializer(), api.post("networks/$id/switch", mapOf("code" to code)))
    /** إشعارات هذا الهاتف: عنوان الخط المفتوح وبطاقته، وما استجد بعد المؤشر، وتجربة */
    suspend fun pushOpen(prefs: PushPrefs): PushOpen = AppJson.decodeFromJsonElement(PushOpen.serializer(), api.post("push/open", prefs.query))
    suspend fun pushInbox(prefs: PushPrefs, cursor: String?): PushInbox = get("push/inbox", prefs.query + ("cursor" to cursor))
    suspend fun pushTest() = act("push/test")
    suspend fun widget(): WidgetData = get("widget")
    suspend fun undo(token: String) = act("undo/$token")
    suspend fun search(q: String): SearchResult = get("search", mapOf("q" to q))
    suspend fun searchActions(): SearchResult = get("search", mapOf("q" to "", "actions" to 1))

    // لوحة التحكم والشبكة ---------------------------------------------
    suspend fun dashboard(): Dashboard = get("dashboard")
    suspend fun routers(): RoutersList = get("routers")
    suspend fun router(id: Long): RouterDetail = get("routers/$id")
    suspend fun routerLive(id: Long): JsonObject = api.get("routers/$id/live")
    suspend fun routerSync(id: Long) = act("routers/$id/sync")
    suspend fun routerReboot(id: Long) = act("routers/$id/reboot")
    suspend fun routerPing(id: Long, address: String, count: Int = 4) = api.post("routers/$id/ping", mapOf("address" to address, "count" to count))

    // إدارة أجهزة MikroTik: النموذج، الأقسام الحية، معالج الربط
    suspend fun routersAll(): RoutersList = get("routers", mapOf("all" to 1))
    suspend fun routerOptions(): RouterOptions = get("routers/options")
    suspend fun routerForm(id: Long): RouterFormData = get("routers/$id/form")
    suspend fun routerSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "routers" else "routers/$id", body)
    suspend fun routerDelete(id: Long) = act("routers/$id/delete")
    suspend fun routerTest(body: Map<String, Any?>): RouterTest = AppJson.decodeFromJsonElement(RouterTest.serializer(), api.post("routers/test", body))
    suspend fun <T> routerTab(s: KSerializer<T>, id: Long, tab: String, query: Map<String, Any?> = emptyMap()): T = load(s, "routers/$id/tab/$tab", query)
    suspend fun routerAction(id: Long, op: String, body: Map<String, Any?> = emptyMap()) = act("routers/$id/action", body + ("op" to op))
    suspend fun routerDisconnect(id: Long, type: String, ref: String, user: String) = act("routers/$id/disconnect", mapOf("type" to type, "ref" to ref, "user" to user))
    suspend fun routerBackup(id: Long, kind: String) = act("routers/$id/backup", mapOf("kind" to kind))
    suspend fun routerTasks(id: Long, op: String) = act("routers/$id/tasks", mapOf("op" to op))
    suspend fun routerKey(id: Long) = act("routers/$id/key")
    suspend fun routerPushCards(id: Long) = act("routers/$id/push-cards")
    suspend fun routerImport(id: Long, body: Map<String, Any?>) = act("routers/$id/import", body)
    suspend fun routerDiagnose(id: Long): Diagnosis = AppJson.decodeFromJsonElement(Diagnosis.serializer(), api.post("routers/$id/diagnose"))
    suspend fun connectStart(body: Map<String, Any?>) = act("routers/connect", body)
    suspend fun connectInfo(id: Long): ConnectInfo = get("routers/connect/$id")
    suspend fun connectStatus(id: Long): ConnectStatus = get("routers/connect/$id/status")
    suspend fun connectToken(id: Long) = act("routers/connect/$id/token")
    suspend fun hotspotDeploy(routerId: Long, mode: String) = act("hotspot/page/deploy", mapOf("mode" to mode, "routers" to listOf(routerId)))
    suspend fun hotspotRestore(routerId: Long) = act("hotspot/page/restore", mapOf("routers" to listOf(routerId)))
    suspend fun hotspotFiles(routerId: Long) = download("hotspot/download/$routerId")

    // الأبراج والمواقع والأنفاق الآمنة
    suspend fun sites(): SitesList = get("sites")
    suspend fun site(id: Long): SiteDetail = get("sites/$id")
    suspend fun siteSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "sites" else "sites/$id", body)
    suspend fun siteDelete(id: Long) = act("sites/$id/delete")
    suspend fun siteLinkAdd(body: Map<String, Any?>) = act("sites/links", body)
    suspend fun siteLinkDelete(id: Long) = act("sites/links/$id/delete")
    suspend fun tunnels(): TunnelsList = get("tunnels")
    suspend fun tunnelCreate(name: String) = act("tunnels", mapOf("name" to name))
    suspend fun tunnelScript(id: Long): TunnelScript = get("tunnels/$id/script")
    suspend fun tunnelRegenerate(id: Long) = act("tunnels/$id/regenerate")
    suspend fun tunnelDelete(id: Long) = act("tunnels/$id/delete")

    // فحص الكابلات ----------------------------------------------------
    suspend fun cables(): CablesIndex = get("cables")
    suspend fun cablePorts(routerId: Long): CablePorts = get("cables/ports", mapOf("router" to routerId))
    suspend fun cableTest(routerId: Long, port: String): CableResult =
        AppJson.decodeFromJsonElement(CableResultReply.serializer(), api.post("cables/test", mapOf("router_id" to routerId, "port" to port))).result
    suspend fun cableDeep(routerId: Long, port: String): CableResult =
        AppJson.decodeFromJsonElement(CableResultReply.serializer(), api.post("cables/deep", mapOf("router_id" to routerId, "port" to port, "confirm" to true))).result
    suspend fun cableCheck(id: Long): CableResult = get<CableResultReply>("cables/checks/$id").result
    suspend fun cableSettings(body: Map<String, Any?>) = act("cables/settings", body)
    suspend fun sessions(page: Int, q: String = "", service: String = "", router: Long? = null): SessionsPage =
        get("sessions", mapOf("page" to page, "q" to q, "service" to service, "router" to router))
    suspend fun disconnect(id: Long) = act("sessions/$id/disconnect")
    suspend fun history(page: Int, q: String = "", service: String = "", router: Long? = null): HistoryPage =
        get("sessions/history", mapOf("page" to page, "q" to q, "service" to service, "router" to router))
    suspend fun alerts(page: Int, unread: Boolean = false, type: String = ""): AlertsPage = get("alerts", mapOf("page" to page, "unread" to if (unread) 1 else null, "type" to type))
    suspend fun alertsReadAll() = act("alerts/read-all")
    suspend fun alertRead(id: Long) = act("alerts/$id/read")
    suspend fun alertsClear() = act("alerts/clear")
    suspend fun report(period: String): Report = get("reports", mapOf("period" to period))
    suspend fun reportRun(type: String, preset: String, from: String, to: String): FullReport =
        get("reports/run", mapOf("type" to type, "preset" to preset, "from" to from, "to" to to))
    suspend fun yearReview(year: Int?): YearReview = get("reports/year", mapOf("year" to year))
    suspend fun power(): PowerList = get("power")
    suspend fun powerDetail(id: Long, range: String): PowerDetail = get("power/$id", mapOf("range" to range))
    suspend fun powerUpdate(id: Long, body: Map<String, Any?>) = act("power/$id", body)
    suspend fun map(): MapData = get("map")
    suspend fun mapOptions(): MapOptions = get("map/options")
    suspend fun mapLive(): List<MapLive> = get<MapLiveList>("map/live").routers
    suspend fun mapHeat(): MapHeat = MapHeat.of(api.get("map/heat"))
    suspend fun mapReplay(date: String?): MapReplay = MapReplay.of(api.get("map/replay", mapOf("date" to date)))
    /** [type]: site أو router أو subscriber أو node */
    suspend fun mapMove(type: String, id: Long, lat: Double, lng: Double) = act("map/position", mapOf("type" to type, "id" to id, "lat" to lat, "lng" to lng))
    suspend fun mapSaveView(lat: Double, lng: Double, zoom: Int) = act("map/view", mapOf("lat" to lat, "lng" to lng, "zoom" to zoom))
    suspend fun mapRouterPlace(id: Long, name: String, lat: Double, lng: Double) =
        act("map/router", mapOf("id" to id, "name" to name, "lat" to "$lat", "lng" to "$lng"))
    suspend fun mapRouterRemove(id: Long) = act("map/router/$id/remove")
    /** إضافة راوتر بمكانه، أو تعديل اسم موجود */
    suspend fun mapNodeSave(id: Long?, name: String, lat: Double? = null, lng: Double? = null) =
        act(if (id == null) "map/nodes" else "map/nodes/$id", mapOf("name" to name, "lat" to lat?.toString(), "lng" to lng?.toString()))
    suspend fun mapNodeDelete(id: Long) = act("map/nodes/$id/delete")
    suspend fun mapLinkAdd(a: String, b: String, type: String, capacity: String, label: String) =
        act("map/links", mapOf("a" to a, "b" to b, "type" to type, "capacity" to capacity, "label" to label))
    /** رابط بين موقعين برقمه، وغيره بصيغة "m3" */
    suspend fun mapLinkDelete(id: String) = act(if (id.startsWith("m")) "map/links/${id.drop(1)}/delete" else "sites/links/$id/delete")
    suspend fun usage(days: Int): Usage = get("usage", mapOf("days" to days))
    suspend fun cap(body: Map<String, Any?>) = act("usage/cap", body)
    suspend fun uncap(kind: String, refId: Long) = act("usage/uncap", mapOf("kind" to kind, "ref_id" to refId))
    suspend fun usageSettings(body: Map<String, Any?>) = act("usage/settings", body)
    suspend fun netDevices(page: Int, q: String = "", blocked: Boolean = false): NetDevicesPage =
        get("net-devices", mapOf("page" to page, "q" to q, "show" to if (blocked) "blocked" else null))
    suspend fun block(mac: String, reason: String) = act("net-devices/block", mapOf("mac" to mac, "reason" to reason))
    suspend fun unblock(mac: String) = act("net-devices/unblock", mapOf("mac" to mac))

    // الكروت -----------------------------------------------------------
    suspend fun cards(page: Int, filters: Map<String, Any?>): CardsPage = get("cards", filters + ("page" to page))
    suspend fun card(id: Long): CardDetail = get("cards/$id")
    suspend fun lookup(q: String): LookupResult = get("cards/lookup", mapOf("q" to q))
    suspend fun cardAction(id: Long, op: String, extra: Map<String, Any?> = emptyMap()) = act("cards/$id/action", extra + ("op" to op))
    suspend fun cardsBulk(body: Map<String, Any?>) = act("cards/bulk", body)
    suspend fun categories(): CategoriesList = get("categories")
    suspend fun batches(page: Int, filters: Map<String, Any?> = emptyMap()): BatchesPage = get("batches", filters + ("page" to page))
    suspend fun batch(id: Long): BatchDetail = get("batches/$id")
    suspend fun batchSave(id: Long, name: String, notes: String) = act("batches/$id", mapOf("name" to name, "notes" to notes))
    /** كل الأجهزة (routers فارغة) أو أجهزة محددة، مع رفع الكروت إلى الأجهزة المضافة */
    suspend fun batchRouters(id: Long, routers: List<Long>, pushNow: Boolean) = act(
        "batches/$id/routers",
        if (routers.isEmpty()) mapOf("router_mode" to "all") else mapOf("router_mode" to "selected", "routers" to routers, "push_now" to pushNow),
    )
    suspend fun batchDelete(id: Long, force: Boolean) = act("batches/$id/delete", mapOf("force" to if (force) 1 else null))
    suspend fun generateOptions(): GenerateOptions = get("cards/options")
    suspend fun generate(body: Map<String, Any?>) = act("cards/generate", body)

    // إدارة الكروت: الفئات، الحسابات الخاصة، الاستيراد، مختصِر الأرقام، إعدادات الأقسام
    suspend fun categoryStats(full: Boolean): CategoryStats = get(if (full) "categories/manage" else "categories")
    suspend fun categoryForm(id: Long?): CategoryForm = get(if (id == null) "categories/form" else "categories/$id/form")
    suspend fun categorySave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "categories" else "categories/$id", body)
    suspend fun categoryDelete(id: Long) = act("categories/$id/delete")
    suspend fun categorySync(id: Long) = act("categories/$id/sync")
    suspend fun categoriesOrder(ids: List<Long>) = act("categories/order", mapOf("ids" to ids))
    suspend fun accounts(page: Int, filters: Map<String, Any?>): AccountsPage = get("accounts", filters + ("page" to page))
    suspend fun accountForm(id: Long?): AccountForm = get(if (id == null) "accounts/form" else "accounts/$id/form")
    suspend fun accountSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "accounts" else "accounts/$id", body)
    suspend fun accountState(id: Long, enable: Boolean) = act("accounts/$id/state", mapOf("enable" to enable))
    suspend fun accountDelete(id: Long) = act("accounts/$id/delete")
    suspend fun importStage(paste: String?, file: Upload?): ImportPreview =
        AppJson.decodeFromJsonElement(ImportPreview.serializer(), api.upload("cards/import", if (paste.isNullOrBlank()) emptyMap() else mapOf("paste" to paste), file))
    suspend fun importPreview(token: String): ImportPreview = get("cards/import/$token")
    suspend fun importCommit(token: String, body: Map<String, Any?>) = act("cards/import/$token", body)
    suspend fun shortener(lookup: String?): ShortenerData = get("shortener", mapOf("lookup" to lookup))
    suspend fun shortenerApply(body: Map<String, Any?>) = act("shortener", body)
    suspend fun moduleSettings(module: String): ModuleSettings = get("settings/module/$module")
    suspend fun moduleSettingsSave(module: String, body: Map<String, Any?>) = act("settings/module/$module", body)

    // Hot Spot: الربط، سجل الدخول، الإعلانات، وصفحة الدخول
    suspend fun hotspotHub(): HotspotHub = get("hotspot")
    suspend fun hotspotDeploySdk(routers: List<Long>) = act("hotspot/deploy", mapOf("routers" to routers))
    suspend fun loginLog(page: Int, filters: Map<String, Any?>): LoginLogPage = get("hotspot/log", filters + ("page" to page))
    suspend fun ads(): AdsData = get("hotspot/ads")
    suspend fun adForm(id: Long?): AdForm = get(if (id == null) "hotspot/ads/form" else "hotspot/ads/$id/form")
    suspend fun adSave(id: Long?, body: Map<String, Any?>, image: Upload?) = send(if (id == null) "hotspot/ads" else "hotspot/ads/$id", body, listOfNotNull(image))
    suspend fun adToggle(id: Long) = act("hotspot/ads/$id/toggle")
    suspend fun adDelete(id: Long) = act("hotspot/ads/$id/delete")
    suspend fun adsOrder(ids: List<Long>) = act("hotspot/ads/order", mapOf("ids" to ids))
    suspend fun adsInterval(seconds: Int) = act("hotspot/ads/settings", mapOf("interval" to seconds))
    suspend fun loginPage(): LoginPageData = get("hotspot/page")
    suspend fun readySave(body: Map<String, Any?>, files: List<Upload>) = send("hotspot/page/ready", body, files)
    /** دفعة من ملفات «صفحتي» (الأخيرة تعيد رسالة النتيجة): paths مسار كل ملف داخل المجلد المختار، بترتيبه في الدفعة */
    suspend fun customUpload(files: List<Upload>, batch: Int = 1, batches: Int = 1, paths: Map<Int, String> = emptyMap()) =
        send("hotspot/page/custom", mapOf("batch" to batch, "batches" to batches, "paths" to paths), files)
    suspend fun customRead(routerId: Long) = act("hotspot/page/custom/read", mapOf("router" to routerId))
    suspend fun customSelectors(body: Map<String, Any?>) = act("hotspot/page/custom/selectors", body)
    suspend fun customDelete() = act("hotspot/page/custom/delete")
    suspend fun customFileDelete(id: Long) = act("hotspot/page/custom/file/$id/delete")
    suspend fun customZip(which: String) = download("hotspot/page/custom/zip/$which")
    suspend fun customLogin(which: String) = download("hotspot/page/custom/download/$which")
    suspend fun customFile(id: Long) = download("hotspot/page/custom/file/$id")
    suspend fun customView(path: String): PageFileView = get("hotspot/page/custom/preview", mapOf("path" to path))
    suspend fun customSource(): PageSource = get("hotspot/page/custom/source")
    suspend fun pageDeploy(mode: String, routers: List<Long>) = act("hotspot/page/deploy", mapOf("mode" to mode, "routers" to routers))
    suspend fun pageRestore(routers: List<Long>) = act("hotspot/page/restore", mapOf("routers" to routers))

    // المنصة: شريط الاشتراك، رسائل المشتركين، الدعم، والاشتراك
    suspend fun platformStatus(): PlatformStatus = get("platform/status")
    suspend fun inbox(page: Int, filter: String?): InboxPage = get("inbox", mapOf("page" to page, "f" to filter))
    suspend fun chat(id: Long): ChatDetail = get("inbox/$id")
    suspend fun chatPoll(id: Long, after: Long): ChatPoll = get("inbox/$id/poll", mapOf("after" to after))
    suspend fun chatReply(id: Long, body: String) = act("inbox/$id/reply", mapOf("body" to body))
    suspend fun chatMode(id: Long, mode: String) = act("inbox/$id/mode", mapOf("mode" to mode))
    suspend fun chatClose(id: Long) = act("inbox/$id/close")
    suspend fun tickets(): TicketsData = get("support")
    suspend fun ticket(id: Long): TicketDetail = get("support/$id")
    suspend fun ticketOpen(subject: String, category: String, body: String) = act("support", mapOf("subject" to subject, "category" to category, "body" to body))
    suspend fun ticketReply(id: Long, body: String) = act("support/$id/reply", mapOf("body" to body))
    suspend fun ticketClose(id: Long) = act("support/$id/close")
    suspend fun billing(): BillingData = get("billing")
    suspend fun billingSubmit(body: Map<String, Any?>, receipt: Upload) = send("billing", body, listOf(receipt))
    suspend fun billingEmail(email: String) = act("billing/email", mapOf("email" to email))
    suspend fun receipt(id: Long) = download("billing/receipt/$id")
    suspend fun invoice(id: Long): InvoiceData = get("billing/invoice/$id")

    // طباعة الكروت وقوالبها
    suspend fun print(): PrintInfo = get("print")

    /** الكروت المطلوب طباعتها؛ المحددة بأرقامها تُطلب على دفعات كي لا يطول الرابط، وما حُذف منها يُتجاوز */
    suspend fun printCards(source: PrintSource): PrintCards {
        if (source !is PrintSource.Ids) return get("print/cards", source.query)
        var none: ApiException? = null
        val parts = source.ids.distinct().chunked(250).mapNotNull { chunk ->
            try {
                get<PrintCards>("print/cards", PrintSource.Ids(chunk).query)
            } catch (e: ApiException) {
                if (e.status != 422) throw e
                none = e
                null
            }
        }
        if (parts.isEmpty()) throw none ?: ApiException(422, "لا توجد كروت ضمن التحديد.")
        return PrintCards(parts.flatMap { it.ids }, parts.flatMap { it.cards }, parts.first().max)
    }

    suspend fun printMark(ids: List<Long>) = act("print/mark", mapOf("ids" to ids))
    suspend fun templateSave(t: PrintTemplate) = act("print/templates", t.body())
    suspend fun templateDelete(id: Long) = act("print/templates/$id/delete")
    suspend fun templateDuplicate(id: Long) = act("print/templates/$id/duplicate")
    suspend fun templateImage(file: Upload) = send("print/upload", emptyMap(), listOf(file))

    /** صورة عامة من الخادم برابطها الكامل (صور تصاميم الكروت والشعار) */
    suspend fun image(url: String): ByteArray? = api.bytes(url)

    // بوت تيليجرام
    suspend fun telegram(): TelegramData = get("telegram")
    suspend fun telegramSave(body: Map<String, Any?>) = act("telegram", body)
    suspend fun telegramTest(token: String, chat: String) = act("telegram/test", mapOf("token" to token, "chat" to chat))
    suspend fun telegramDetect(token: String): TgDetect = AppJson.decodeFromJsonElement(TgDetect.serializer(), api.post("telegram/detect", mapOf("token" to token)))
    suspend fun telegramCustomerTest(token: String) = act("telegram/customer-test", mapOf("token" to token))
    suspend fun telegramConnect() = act("telegram/connect")
    suspend fun telegramReport(type: String, month: String? = null) = act("telegram/report", mapOf("type" to type, "month" to month), long = month != null)
    suspend fun telegramStaffUnlink(id: Long) = act("telegram/staff/$id/unlink")
    suspend fun telegramLinks(page: Int, q: String): TgLinksPage = get("telegram/links", mapOf("page" to page, "q" to q))
    suspend fun telegramUnlink(id: Long) = act("telegram/links/$id/delete")

    // إعدادات الانقطاعات والنظام، النسخ الاحتياطي، والخادم
    suspend fun outageSettings(): ModuleSettings = get("outages/settings", mapOf("alerts" to 1))
    suspend fun outageSettingsSave(body: Map<String, Any?>) = act("outages/settings", body)
    suspend fun systemSettings(): SystemSettings = get("settings/system")
    suspend fun systemSave(section: String, body: Map<String, Any?>, files: List<Upload> = emptyList()) =
        if (files.isEmpty()) act("settings", body + ("section" to section)) else send("settings", body + ("section" to section), files)
    suspend fun backups(): BackupsData = get("settings/backups")
    suspend fun backupCreate() = act("settings/backup", long = true)
    suspend fun backupDownload(name: String) = download("settings/backup/download", mapOf("file" to name))
    suspend fun backupDelete(name: String) = act("settings/backup/delete", mapOf("file" to name))
    suspend fun backupRestore(body: Map<String, Any?>, files: List<Upload>) = send("settings/backup/restore", body, files, long = true)
    suspend fun drive(): DriveData = get("settings/gdrive")
    /** رابط موافقة Google، يُفتح في متصفح الهاتف */
    suspend fun driveConnect(): JsonObject = api.post("settings/gdrive/connect")
    suspend fun driveSave(body: Map<String, Any?>) = act("settings/gdrive", body)
    suspend fun driveNow() = act("settings/gdrive/now", long = true)
    suspend fun driveDelete(id: String) = act("settings/gdrive/delete", mapOf("id" to id))
    suspend fun driveRestore(id: String, confirm: String) = act("settings/gdrive/restore", mapOf("id" to id, "confirm" to confirm), long = true)
    suspend fun driveDisconnect() = act("settings/gdrive/disconnect")
    suspend fun driveClient(id: String, secret: String) = act("settings/gdrive/client", mapOf("client_id" to id, "client_secret" to secret))
    suspend fun server(): ServerStatus = get("server")
    suspend fun serverBackup() = act("server/backup")
    suspend fun serverSettings(body: Map<String, Any?>) = act("server/settings", body)
    suspend fun serverTest(token: String, chat: String) = act("server/test", mapOf("token" to token, "chat" to chat))
    suspend fun serverDetect(token: String): TgDetect = AppJson.decodeFromJsonElement(TgDetect.serializer(), api.post("server/detect", mapOf("token" to token)))
    suspend fun monitor(tab: String, page: Int, filters: Map<String, Any?>): MonitorPage = get("monitor", filters + mapOf("tab" to tab, "page" to page))
    suspend fun monitorDelete(ids: List<Long>) = act("monitor/delete", mapOf("ids" to ids))
    suspend fun monitorDeleteMatching(filters: Map<String, Any?>) = act("monitor/delete", filters + ("all_matching" to true))

    // المشتركون --------------------------------------------------------
    suspend fun subscribers(page: Int, filters: Map<String, Any?>): SubscribersPage = get("subscribers", filters + ("page" to page))
    suspend fun subscriber(id: Long): SubscriberDetail = get("subscribers/$id")
    suspend fun subscriberOptions(): SubscriberOptions = get("subscribers/options")
    suspend fun subscriberSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "subscribers" else "subscribers/$id", body)
    suspend fun subscriberDelete(id: Long) = act("subscribers/$id/delete")
    suspend fun subscriberRenew(id: Long, body: Map<String, Any?>) = act("subscribers/$id/renew", body)
    suspend fun subscriberTransaction(id: Long, body: Map<String, Any?>) = act("subscribers/$id/transaction", body)
    suspend fun subscriberStatus(id: Long, status: String, reason: String = "") = act("subscribers/$id/status", mapOf("status" to status, "reason" to reason))
    suspend fun subscriberAction(id: Long, action: String, extra: Map<String, Any?> = emptyMap()) = act("subscribers/$id/action", extra + ("action" to action))
    suspend fun importInfo(): SmartImportInfo = get("subscribers/import")
    /** ترتيب القائمة أو الصور في صفوف؛ قراءة الصور قد تأخذ دقيقتين */
    suspend fun importParse(text: String, images: List<Upload>): ImportRows =
        AppJson.decodeFromJsonElement(ImportRows.serializer(), api.upload("subscribers/import/parse", listOf("text" to text), images, long = true))
    suspend fun importSave(rows: List<ImportRow>, plan: Long?, router: Long?) = act(
        "subscribers/import/save",
        mapOf("rows" to AppJson.encodeToJsonElement(ListSerializer(ImportRow.serializer()), rows), "plan_id" to plan, "router_id" to router), long = true,
    )
    suspend fun plans(): PlansList = get("plans")
    suspend fun areas(): AreasList = get("areas")
    suspend fun planSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "plans" else "plans/$id", body)
    suspend fun planDelete(id: Long) = act("plans/$id/delete")
    suspend fun plansOrder(ids: List<Long>) = act("plans/order", mapOf("ids" to ids))
    suspend fun areaSave(id: Long?, name: String, notes: String?) = act("areas", mapOf("id" to id, "name" to name, "notes" to notes))
    suspend fun areaDelete(id: Long) = act("areas/$id/delete")

    // المبيعات والموزعون ----------------------------------------------
    suspend fun sales(page: Int, filters: Map<String, Any?>): SalesPage = get("sales", filters + ("page" to page))
    suspend fun sale(id: Long): SaleDetail = get("sales/$id")
    suspend fun saleOptions(): SaleOptions = get("sales/options")
    suspend fun saleCreate(body: Map<String, Any?>) = act("sales", body)
    /** التحديد يُرسل في جسم الطلب: أرقام الكروت (ids) أو كل نتائج فلاتر القائمة (all_matching) */
    suspend fun saleSelection(selection: Map<String, Any?>): SaleSelection =
        AppJson.decodeFromJsonElement(SaleSelection.serializer(), api.post("sales/selection", selection))
    suspend fun saleCancel(id: Long) = act("sales/$id/cancel")
    suspend fun distributors(): DistributorsList = get("distributors")
    suspend fun distributor(id: Long): DistributorDetail = get("distributors/$id")
    suspend fun distributorSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "distributors" else "distributors/$id", body)
    suspend fun distributorPayment(id: Long, amount: String, method: String, notes: String) = act("distributors/$id/payment", mapOf("amount" to amount, "method" to method, "notes" to notes))
    suspend fun distributorDelete(id: Long) = act("distributors/$id/delete")

    // الرسائل والمخزون -------------------------------------------------
    suspend fun smsInfo(): SmsInfo = get("sms")
    suspend fun smsCount(body: Map<String, Any?>): JsonObject = api.get("sms/count", body)
    suspend fun smsSend(body: Map<String, Any?>) = act("sms", body)
    suspend fun smsLog(page: Int, q: String = "", kind: String = ""): SmsPage = get("sms/log", mapOf("page" to page, "q" to q, "kind" to kind))
    suspend fun smsMessage(id: Long, status: String = ""): SmsDetail = get("sms/log/$id", mapOf("status" to status))
    suspend fun smsRetry(id: Long) = act("sms/log/$id/retry")
    suspend fun smsRecipients(q: String): PickList = get("sms/recipients", mapOf("q" to q))
    suspend fun smsSettings(): SmsSettings = get("sms/settings")
    suspend fun smsSettingsSave(body: Map<String, Any?>) = act("sms/settings", body)
    suspend fun smsStatus(): JsonObject = api.post("sms/status")
    suspend fun smsTest(phone: String): JsonObject = api.post("sms/test", mapOf("phone" to phone))
    suspend fun smsTemplateSave(id: Long?, name: String, body: String) = act("sms/templates", mapOf("id" to id, "name" to name, "body" to body))
    suspend fun smsTemplateDelete(id: Long) = act("sms/templates/$id/delete")
    suspend fun inventory(q: String = "", category: String = "", state: String = ""): InventoryList = get("inventory", mapOf("q" to q, "category" to category, "state" to state))
    suspend fun inventoryItem(id: Long): InventoryDetail = get("inventory/$id")
    suspend fun inventorySave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "inventory" else "inventory/$id", body)
    suspend fun inventoryDelete(id: Long) = act("inventory/$id/delete")
    suspend fun inventoryMove(id: Long, body: Map<String, Any?>) = act("inventory/$id/move", body)
    suspend fun units(page: Int, filters: Map<String, Any?>): UnitsPage = get("inventory/units", filters + ("page" to page))
    suspend fun unit(id: Long): UnitDetail = get("inventory/units/$id")
    suspend fun unitSave(id: Long, body: Map<String, Any?>) = act("inventory/units/$id", body)
    suspend fun unitAction(id: Long, body: Map<String, Any?>) = act("inventory/units/$id/action", body)
    suspend fun unitDelete(id: Long) = act("inventory/units/$id/delete")
    suspend fun movements(page: Int, filters: Map<String, Any?>): MovesPage = get("inventory/movements", filters + ("page" to page))
    suspend fun subscriberLookup(q: String): SubLookupList = get("subscribers/lookup", mapOf("q" to q))

    // التشغيل ----------------------------------------------------------
    suspend fun outages(page: Int, state: String = "", cause: String = ""): OutagesPage = get("outages", mapOf("page" to page, "state" to state, "cause" to cause))
    suspend fun outage(id: Long): OutageDetail = get("outages/$id")
    suspend fun outageSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "outages" else "outages/$id", body)
    suspend fun outageClose(id: Long) = act("outages/$id/close")
    suspend fun outageDelete(id: Long) = act("outages/$id/delete")
    suspend fun outageCompensate(id: Long) = act("outages/$id/compensate")
    suspend fun tasks(page: Int, filters: Map<String, Any?>): TasksPage = get("maintenance", filters + ("page" to page))
    suspend fun task(id: Long): TaskDetail = get("maintenance/$id")
    suspend fun taskOptions(): TaskOptions = get("maintenance/options")
    suspend fun taskSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "maintenance" else "maintenance/$id", body)
    suspend fun taskStatus(id: Long, status: String, result: String = "") = act("maintenance/$id/status", mapOf("status" to status, "result" to result))
    suspend fun taskAddPart(id: Long, itemId: Long, qty: String) = act("maintenance/$id/parts", mapOf("item_id" to itemId, "qty" to qty))
    suspend fun taskRemovePart(id: Long, partId: Long) = act("maintenance/$id/parts/$partId/delete")
    suspend fun taskDelete(id: Long) = act("maintenance/$id/delete")

    // العمل الميداني
    suspend fun fieldTasks(): FieldTasks = get("field/tasks")

    /** إرسال زيارة سُجّلت على الجهاز. الرد يحمل رقمها نفسه، وإلا فلم تُسجّل */
    suspend fun fieldVisit(v: Visit, photo: ByteArray?) {
        val fields = listOf("actor" to v.actor, "receipt" to v.receipt, "note" to v.note, "item" to v.item.toString(), "qty" to v.qty)
        // الشبكة في الميدان بطيئة غالباً: مهلة أطول من الطلب العادي
        val r = api.upload("field/sync/${v.task}", fields, listOfNotNull(photo?.let { Upload("photo", "visit.jpg", "image/jpeg", it) }), long = true)
        if (r.str("receipt") != v.receipt) throw ApiException(200, "رد غير متوقع من الخادم.")
    }
    suspend fun fieldPhoto(task: Long, report: Long): Download = api.download("field/photo/$task/$report")
    suspend fun expenses(month: String?, page: Int, category: String = "", q: String = ""): ExpensesPage = get("expenses", mapOf("month" to month, "page" to page, "category" to category, "q" to q))
    suspend fun download(path: String, query: Map<String, Any?> = emptyMap(), body: Map<String, Any?>? = null): Download = api.download(path, query, body)
    suspend fun expenseSave(body: Map<String, Any?>) = act("expenses", body)
    suspend fun expenseDelete(id: Long) = act("expenses/$id/delete")
    suspend fun partnerSave(body: Map<String, Any?>) = act("expenses/partners", body)
    suspend fun partnerDelete(id: Long) = act("expenses/partners/$id/delete")
    suspend fun audit(page: Int, filters: Map<String, Any?>): AuditPage = get("audit", filters + ("page" to page))
    suspend fun jobs(page: Int): JobsPage = get("jobs", mapOf("page" to page))
    suspend fun jobStep(id: Long): JobState = AppJson.decodeFromJsonElement(JobState.serializer(), api.post("jobs/$id/step"))
    suspend fun jobCancel(id: Long) = act("jobs/$id/cancel")

    // الموظفون ---------------------------------------------------------
    suspend fun employees(): EmployeesList = get("employees")
    suspend fun employee(id: Long): EmployeeDetail = get("employees/$id")
    suspend fun employeeOptions(): EmployeeOptions = get("employees/options")
    suspend fun employeeSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "employees" else "employees/$id", body)
    suspend fun employeeDelete(id: Long) = act("employees/$id/delete")
    suspend fun employeeLogout(id: Long) = act("employees/$id/logout")
    suspend fun employeeReset2fa(id: Long) = act("employees/$id/2fa/reset")

    // صفحات خادم 2.8.0 ------------------------------------------------
    suspend fun control(): ControlRoom = get("control")
    suspend fun dashDetails(): DashDetails = get("dashboard/details")
    suspend fun dashAdaptive(on: Boolean) = act("dashboard/adaptive", mapOf("enabled" to if (on) 1 else 0))
    suspend fun operations(tab: String, from: String, to: String, sites: List<Long> = emptyList()): OperationsData =
        get("operations", mapOf("tab" to tab, "from" to from.ifBlank { null }, "to" to to.ifBlank { null }, "sites" to sites.takeIf { it.isNotEmpty() }))
    suspend fun operationsSave(body: Map<String, Any?>) = act("operations", body)

    // مسارات الشبكة
    suspend fun metroWindow(at: String? = null): MetroWindow = MetroWindow.parse(api.get("metro/window", mapOf("at" to at)))
    suspend fun metroCapacity(): MetroCapacity = MetroCapacity.parse(api.get("metro/capacity"))
    suspend fun metroProfile(body: Map<String, Any?>) = act("metro/profile", body)

    // خطوط الإنترنت
    suspend fun lines(): LinesList = get("lines")
    suspend fun lineOptions(id: Long? = null): LineOptions = get("lines/options", mapOf("id" to id))
    suspend fun line(id: Long, range: String): LineDetail = get("lines/$id", mapOf("range" to range))
    suspend fun lineSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "lines" else "lines/$id", body)
    suspend fun lineApply(id: Long) = act("lines/$id/apply")
    suspend fun lineDelete(id: Long) = act("lines/$id/delete")
    suspend fun linesSettings(alerts: Boolean, sms: Boolean) = act("lines/settings", mapOf("alerts" to alerts, "sms" to sms))
    suspend fun linesDiscover(routerId: Long): LineDiscovery =
        AppJson.decodeFromJsonElement(LineDiscovery.serializer(), api.post("lines/discover", mapOf("router_id" to routerId)))

    // جودة الروابط
    suspend fun links(): LinksList = get("links")
    suspend fun linkOptions(): LinkOptions = get("links/options")
    suspend fun link(id: Long, range: String): LinkDetail = get("links/$id", mapOf("range" to range))
    suspend fun linkSave(id: Long?, body: Map<String, Any?>) = act(if (id == null) "links" else "links/$id", body)
    suspend fun linkCheck(id: Long) = act("links/$id/check")
    suspend fun linkDelete(id: Long) = act("links/$id/delete")
    suspend fun linksSettings(body: Map<String, Any?>) = act("links/settings", body)
    suspend fun linksDiscover(routerId: Long): LinkDiscovery =
        AppJson.decodeFromJsonElement(LinkDiscovery.serializer(), api.post("links/discover", mapOf("router_id" to routerId)))

    // RADIUS
    suspend fun radius(): RadiusInfo = get("radius")
    suspend fun radiusSave(body: Map<String, Any?>) = act("radius", body)
    suspend fun radiusApply() = act("radius/apply")
    suspend fun radiusTest() = act("radius/test")
    suspend fun radiusSync() = act("radius/sync")

    // الشبكة الآمنة
    suspend fun filter(): FilterInfo = get("filter")
    suspend fun filterSettings(body: Map<String, Any?>) = act("filter/settings", body)
    suspend fun filterToggle(routerId: Long, enabled: Boolean) = act("filter/$routerId", mapOf("enabled" to enabled))
    suspend fun filterApply(routerId: Long) = act("filter/$routerId/apply")
    suspend fun filterRemoveAll() = act("filter/remove-all")

    // الدخول إلى الأجهزة
    suspend fun deviceLogins(page: Int, f: String, router: Long?): DeviceLoginsPage = get("logins", mapOf("page" to page, "f" to f, "router" to router))
    suspend fun deviceLoginsSettings(body: Map<String, Any?>) = act("logins/settings", body)
    suspend fun knownAdd(address: String, note: String) = act("logins/known", mapOf("address" to address, "note" to note))
    suspend fun knownDelete(id: Long) = act("logins/known/$id/delete")

    // الفواتير والعقود
    suspend fun bills(): BillsList = get("bills")
    suspend fun billSave(body: Map<String, Any?>) = act("bills", body)
    suspend fun billPay(id: Long) = act("bills/$id/pay")
    suspend fun billToggle(id: Long) = act("bills/$id/toggle")
    suspend fun billDelete(id: Long) = act("bills/$id/delete")

    // العمولات والأهداف
    suspend fun commissions(month: String?): CommissionsBoard = get("commissions", mapOf("month" to month))
    suspend fun commissionsSave(body: Map<String, Any?>) = act("commissions", body)
    suspend fun commissionSettle(distributor: Long, month: String) = act("distributors/$distributor/commission/settle", mapOf("month" to month))
    suspend fun commissionUnsettle(distributor: Long, month: String) = act("distributors/$distributor/commission/unsettle", mapOf("month" to month))

    // حاسبة «لو»
    suspend fun whatIf(query: Map<String, Any?>): WhatIfData = get("whatif", query)

    // المساعد ----------------------------------------------------------
    suspend fun assistantInfo(): AssistantInfo = get("assistant")
    suspend fun assistantAsk(messages: List<Map<String, String>>): AiReply =
        AppJson.decodeFromJsonElement(AiReply.serializer(), api.post("assistant", mapOf("messages" to messages)))
    suspend fun assistantConfirm(id: String, values: Map<String, Any?>): AiResult =
        AppJson.decodeFromJsonElement(AiResult.serializer(), api.post("assistant/confirm", mapOf("id" to id, "values" to values)))
}
