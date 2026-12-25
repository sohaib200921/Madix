package com.madixnexus.android.data

import com.madixnexus.android.core.Prose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// ميزات المنصة داخل نظام الزبون: الاشتراك، الدعم، ورسائل المشتركين
// ---------------------------------------------------------------------

/** إعلان من المنصة يظهر في أعلى التطبيق */
@Serializable
data class PlatformNotice(val id: Long = 0, val title: Prose = "", val body: Prose = "", val level: String = "info")

@Serializable
data class PlatformBanner(val text: Prose = "", val level: String = "info")

/** حالة الاشتراك وشريطه، والإعلانات، وشارات الرسائل والدعم */
@Serializable
data class PlatformStatus(
    val phase: String = "ok",
    val trial: Boolean = false,
    /** readonly | grace | trial | expiring | null */
    val bar: String? = null,
    val end: String? = null,
    @SerialName("phase_ends") val phaseEnds: String? = null,
    @SerialName("days_left") val daysLeft: Int? = null,
    val whatsapp: String? = null,
    val announcement: PlatformBanner? = null,
    val announcements: List<PlatformNotice> = emptyList(),
    @SerialName("inbox_waiting") val inboxWaiting: Int = 0,
    @SerialName("support_unread") val supportUnread: Int = 0,
)

/** سبب توقف الحساب كله (يرفقه الخادم برده حين يُمنع الحساب) */
data class AccountBlocked(val title: String, val reason: String, val severe: Boolean, val whatsapp: String?)

// ---------------------------------------------------------------------
// رسائل المشتركين على واتساب المنصة
// ---------------------------------------------------------------------

@Serializable
data class ChatRow(
    val id: Long = 0,
    val name: String = "",
    val phone: String = "",
    @SerialName("subscriber_id") val subscriberId: Long? = null,
    @SerialName("last_message") val lastMessage: String = "",
    @SerialName("last_at") val lastAt: String? = null,
    val unread: Int = 0,
    val mode: String = "bot",
    val handler: String = "",
    val status: String = "open",
    @SerialName("needs_human") val needsHuman: Boolean = false,
    @SerialName("wa_expired") val waExpired: Boolean = false,
) {
    /** بانتظار رد صاحب الشبكة */
    val mine: Boolean get() = needsHuman && status == "open" && handler == "network"
}

@Serializable
data class InboxPage(
    val items: List<ChatRow> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val filter: String = "open",
    val waiting: Int = 0,
)

data class InboxExtra(val filter: String, val waiting: Int)

@Serializable
data class ChatInfo(
    val id: Long = 0,
    val name: String = "",
    @SerialName("wa_name") val waName: String = "",
    val phone: String = "",
    val channel: String = "",
    @SerialName("channel_label") val channelLabel: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    val mode: String = "bot",
    val handler: String = "",
    val status: String = "open",
    @SerialName("needs_human") val needsHuman: Boolean = false,
    @SerialName("wa_expired") val waExpired: Boolean = false,
)

@Serializable
data class ChatMessage(
    val id: Long = 0,
    /** user | bot | staff | note */
    val role: String = "",
    val body: String = "",
    val sender: String = "",
    val side: String = "",
    val at: String? = null,
)

@Serializable
data class ChatSubscriber(
    val id: Long = 0,
    val name: String = "",
    val plan: String = "",
    val state: String = "",
    @SerialName("state_label") val stateLabel: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val balance: Double = 0.0,
)

@Serializable
data class ChatDetail(val chat: ChatInfo = ChatInfo(), val messages: List<ChatMessage> = emptyList(), val subscribers: List<ChatSubscriber> = emptyList())

@Serializable
data class ChatPoll(
    val messages: List<ChatMessage> = emptyList(),
    val mode: String = "bot",
    val handler: String = "",
    val status: String = "open",
    @SerialName("needs_human") val needsHuman: Boolean = false,
    @SerialName("wa_expired") val waExpired: Boolean = false,
)

// ---------------------------------------------------------------------
// الدعم
// ---------------------------------------------------------------------

@Serializable
data class Ticket(
    val id: Long = 0,
    val subject: String = "",
    val category: String = "",
    @SerialName("category_label") val categoryLabel: String = "",
    val status: String = "open",
    @SerialName("status_label") val statusLabel: String = "",
    val unread: Boolean = false,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
)

@Serializable
data class TicketsData(val items: List<Ticket> = emptyList(), val categories: List<KeyLabel> = emptyList())

@Serializable
data class TicketMessage(val id: Long = 0, val mine: Boolean = false, val sender: String = "", val body: String = "", val at: String? = null)

@Serializable
data class TicketDetail(val ticket: Ticket = Ticket(), val messages: List<TicketMessage> = emptyList())

// ---------------------------------------------------------------------
// الاشتراك
// ---------------------------------------------------------------------

@Serializable
data class BillingAccount(
    val name: String = "",
    val slug: String = "",
    val status: String = "",
    val trial: Boolean = false,
    val phase: String = "ok",
    @SerialName("phase_label") val phaseLabel: String = "",
    val end: String? = null,
    @SerialName("phase_ends") val phaseEnds: String? = null,
    @SerialName("days_left") val daysLeft: Int? = null,
    val email: String = "",
    @SerialName("plan_id") val planId: Long? = null,
    @SerialName("plan_name") val planName: String? = null,
)

@Serializable
data class PlatformPlan(
    val id: Long = 0,
    val name: String = "",
    val tagline: String = "",
    val price: Double = 0.0,
    val months: Int = 1,
    @SerialName("months_label") val monthsLabel: String = "",
    val lines: List<String> = emptyList(),
    val featured: Boolean = false,
    val current: Boolean = false,
)

@Serializable
data class BankAccount(val id: Long = 0, val label: String = "", val holder: String = "", val number: String = "", val details: String = "")

@Serializable
data class TransferRequest(
    val id: Long = 0,
    val amount: Double = 0.0,
    val currency: String = "",
    @SerialName("plan_name") val planName: String = "",
    val months: Int = 0,
    @SerialName("months_label") val monthsLabel: String = "",
    @SerialName("bank_label") val bankLabel: String? = null,
    val reference: String? = null,
    val status: String = "pending",
    @SerialName("status_label") val statusLabel: String = "",
    @SerialName("admin_note") val adminNote: String? = null,
    /** image | pdf | null */
    val receipt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class PlatformPayment(
    val id: Long = 0,
    val amount: Double = 0.0,
    val currency: String = "",
    @SerialName("plan_name") val planName: String? = null,
    val months: Int = 0,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("invoice_no") val invoiceNo: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class WhatsAppContact(val number: String = "", val link: String = "")

@Serializable
data class BillingData(
    val account: BillingAccount = BillingAccount(),
    val plans: List<PlatformPlan> = emptyList(),
    val banks: List<BankAccount> = emptyList(),
    val requests: List<TransferRequest> = emptyList(),
    val payments: List<PlatformPayment> = emptyList(),
    val currency: String = "",
    val whatsapp: WhatsAppContact? = null,
    val pending: Int = 0,
)

@Serializable
data class Invoice(
    val id: Long = 0,
    val no: String = "",
    val date: String? = null,
    @SerialName("tenant_name") val tenantName: String = "",
    @SerialName("owner_name") val ownerName: String = "",
    val phone: String = "",
    val slug: String = "",
    val method: String = "",
    val note: String = "",
    @SerialName("plan_name") val planName: String = "",
    @SerialName("months_label") val monthsLabel: String = "",
    @SerialName("paid_until") val paidUntil: String? = null,
    val amount: Double = 0.0,
    val currency: String = "",
)

@Serializable
data class InvoiceIssuer(val name: String = "", val tagline: String = "", val whatsapp: String = "")

@Serializable
data class InvoiceData(val invoice: Invoice = Invoice(), val platform: InvoiceIssuer = InvoiceIssuer(), val note: String = "")
