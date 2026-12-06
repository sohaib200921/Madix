package com.madixnexus.android.data

import com.madixnexus.android.core.AppJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlin.math.max
import kotlin.math.roundToLong

// ---------------------------------------------------------------------
// طباعة الكروت: قوالب الموقع بتصميمها كما يحفظه المصمّم، والكروت المطلوب طباعتها
// المقاسات بالملّيمتر، والمواضع نِسَب مئوية من الكرت، والخط بالنقطة (كما في الموقع)
// ---------------------------------------------------------------------

/** خلفية الكرت وإطاره */
@Serializable
data class CardStyle(
    val bg: String = "#ffffff",
    val image: String? = null,
    val border: Boolean = false,
    val borderColor: String = "#94a3b8",
    val radius: Double = 0.0,
    val cutMarks: Boolean = false,
)

/** عنصر على الكرت: نص، أو رمز QR، أو صورة، أو شعار الشبكة، أو مستطيل */
@Serializable
data class CardElement(
    val id: String = "",
    val type: String = "text",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val w: Double = 50.0,
    val text: String = "",
    val size: Double = 9.0,
    val weight: Int = 400,
    val color: String = "#111111",
    val align: String = "center",
    val font: String = "sans",
    val ls: Double = 0.0,
    val bg: String = "",
    val radius: Double = 0.0,
    val fit: Boolean = true,
    val data: String = "{username}",
    val src: String? = null,
    val h: Double = 20.0,
)

@Serializable
data class CardDesign(val card: CardStyle = CardStyle(), val elements: List<CardElement> = emptyList())

@Serializable
data class PrintTemplate(
    val id: Long = 0,
    val name: String = "",
    val paper: String = "A4",
    @SerialName("paper_width") val paperWidth: Double = 210.0,
    @SerialName("paper_height") val paperHeight: Double = 297.0,
    val cols: Int = 4,
    val rows: Int = 10,
    @SerialName("margin_top") val marginTop: Double = 8.0,
    @SerialName("margin_right") val marginRight: Double = 8.0,
    @SerialName("margin_bottom") val marginBottom: Double = 8.0,
    @SerialName("margin_left") val marginLeft: Double = 8.0,
    @SerialName("gap_x") val gapX: Double = 2.0,
    @SerialName("gap_y") val gapY: Double = 2.0,
    @SerialName("category_id") val categoryId: Long? = null,
    @SerialName("category_name") val categoryName: String? = null,
    @SerialName("is_default") val isDefault: Boolean = false,
    val design: CardDesign = CardDesign(),
) {
    val perPage: Int get() = max(1, cols) * max(1, rows)

    /** عرض الكرت كما يحسبه الموقع: مقرّب لجزء من مئة من الملّيمتر */
    val cardWidth: Double get() = max(1.0, round2((paperWidth - marginLeft - marginRight - gapX * (cols - 1)) / max(1, cols)))

    val cardHeight: Double get() = max(1.0, round2((paperHeight - marginTop - marginBottom - gapY * (rows - 1)) / max(1, rows)))

    val landscape: Boolean get() = paperWidth > paperHeight

    /** عدد الصفحات لعدد من الكروت */
    fun pages(cards: Int): Int = if (cards <= 0) 0 else (cards + perPage - 1) / perPage

    private fun round2(v: Double) = (v * 100).roundToLong() / 100.0
}

/** حقول حفظ القالب كما يرسلها مصمّم الموقع (الورق القياسي بمقاسه واتجاهه، والمخصص بمقاسه) */
fun PrintTemplate.body(): Map<String, Any?> = mapOf(
    "id" to id.takeIf { it > 0 },
    "name" to name.trim(),
    "paper" to paper,
    "paper_width" to paperWidth,
    "paper_height" to paperHeight,
    "orientation" to if (landscape) "landscape" else "portrait",
    "cols" to cols,
    "rows" to rows,
    "margin_top" to marginTop,
    "margin_right" to marginRight,
    "margin_bottom" to marginBottom,
    "margin_left" to marginLeft,
    "gap_x" to gapX,
    "gap_y" to gapY,
    "design" to AppJson.encodeToJsonElement(CardDesign.serializer(), design),
    "category_id" to categoryId,
    "is_default" to isDefault,
)

@Serializable
data class PrintBatch(val id: Long = 0, val name: String = "", val cards: Int = 0, val unprinted: Int = 0)

@Serializable
data class PrintCategory(val id: Long = 0, val name: String = "", val unprinted: Int = 0)

@Serializable
data class PrintPaper(val key: String = "", val label: String = "", val width: Double = 0.0, val height: Double = 0.0)

@Serializable
data class PrintField(val key: String = "", val label: String = "")

@Serializable
data class PrintCan(val print: Boolean = false, val templates: Boolean = false)

/** صفحة الطباعة: القوالب، والدفعات والباقات بعدد غير المطبوع، وصور التصاميم بروابطها */
@Serializable
data class PrintInfo(
    val templates: List<PrintTemplate> = emptyList(),
    val batches: List<PrintBatch> = emptyList(),
    val categories: List<PrintCategory> = emptyList(),
    val papers: List<PrintPaper> = emptyList(),
    val fields: List<PrintField> = emptyList(),
    @SerialName("sample") private val rawSample: Map<String, String?> = emptyMap(),
    val logo: String? = null,
    val images: Map<String, String> = emptyMap(),
    val max: Int = 5000,
    val can: PrintCan = PrintCan(),
) {
    /** قيم المتغيرات لمثال الكرت (القيمة الغائبة نص فارغ كما في الموقع) */
    @Transient
    val sample: Map<String, String> = rawSample.mapValues { it.value.orEmpty() }
}

/** الكروت المطلوب طباعتها بقيم متغيراتها ({username} و{price}...) */
@Serializable
data class PrintCards(
    val ids: List<Long> = emptyList(),
    @SerialName("cards") private val rawCards: List<Map<String, String?>> = emptyList(),
    val max: Int = 5000,
) {
    /** قيم كل كرت (القيمة الغائبة نص فارغ كما في الموقع) */
    @Transient
    val cards: List<Map<String, String>> = rawCards.map { m -> m.mapValues { it.value.orEmpty() } }
}

/** مصدر الكروت المطلوب طباعتها */
sealed interface PrintSource {
    val query: Map<String, Any?>

    data class Batch(val id: Long, val unprinted: Boolean) : PrintSource {
        override val query get() = mapOf("source" to "batch", "batch" to id, "unprinted" to if (unprinted) 1 else null)
    }

    data class Category(val id: Long, val count: Int, val unprinted: Boolean) : PrintSource {
        override val query get() = mapOf("source" to "category", "category" to id, "count" to count, "unprinted" to if (unprinted) 1 else null)
    }

    data class Range(val from: Long, val to: Long) : PrintSource {
        override val query get() = mapOf("source" to "range", "from" to from, "to" to to)
    }

    data class Sale(val id: Long) : PrintSource {
        override val query get() = mapOf("source" to "sale", "sale" to id)
    }

    /** كروت محددة بأرقامها (تُطلب على دفعات كي لا يطول الرابط) */
    data class Ids(val ids: List<Long>) : PrintSource {
        override val query get() = mapOf("source" to "ids", "ids" to ids.joinToString(","))
    }

    /** «كل النتائج» في قائمة الكروت بفلاترها: أول الكروت حتى الحد، كتحديدها للطباعة في الموقع */
    data class Filter(val filters: Map<String, String>) : PrintSource {
        override val query get() = filters + ("source" to "filter")
    }
}
