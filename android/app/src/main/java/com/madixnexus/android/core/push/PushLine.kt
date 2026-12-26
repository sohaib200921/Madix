package com.madixnexus.android.core.push

import com.madixnexus.android.core.AppJson
import com.madixnexus.android.core.net.ApiException
import com.madixnexus.android.core.str
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.Call
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.random.Random

/**
 * الخط المفتوح مع الخادم: يقول الخادم «هناك جديد» فقط، والمحتوى يُطلب بجلسة الحساب ([check]).
 * ينقطع مع كل تبديل شبكة أو نوم طويل، فيُعاد فتحه وحده بفواصل تتباعد، ويبدأ دائماً بفحص ما فات.
 */
internal class PushLine(
    http: OkHttpClient,
    private val address: (path: String) -> HttpUrl,
    private val open: suspend () -> PushOpen,
    private val check: suspend () -> Unit,
    private val state: (PushState) -> Unit,
    /** أقصى ما يُنتظر الآن بلا خبر من الخادم، بالملّي ثانية: بعده يوقظ المنبّه الخط */
    private val expect: (Long) -> Unit,
    private val now: () -> Long,
    private val random: Random = Random.Default,
) {
    // HTTP/1.1: اتصال لهذا الخط وحده، يُغلق معه ولا يشاركه غيره
    private val client = http.newBuilder().protocols(listOf(Protocol.HTTP_1_1)).callTimeout(0, TimeUnit.SECONDS).retryOnConnectionFailure(false)

    private val nudges = Channel<Unit>(Channel.CONFLATED)

    @Volatile private var call: Call? = null
    @Volatile private var heardAt = 0L
    @Volatile private var patience = 0L

    /** المنبّه: خط لم ينبض في موعده مات بصمت فيُفتح من جديد، ومن ينتظر المحاولة التالية يحاول الآن */
    fun poke() {
        if (heardAt > 0 && now() - heardAt > patience) call?.cancel()
        nudges.trySend(Unit)
    }

    /** انتقل الهاتف إلى شبكة أخرى: الاتصال القديم على السابقة */
    fun moved() {
        call?.cancel()
        nudges.trySend(Unit)
    }

    /** يعمل حتى يُلغى، أو حتى يرفض الخادم الجلسة نفسها */
    suspend fun run() {
        var fails = 0
        while (true) {
            state(PushState.Connecting)
            expect(PAUSE_MAX + SPARE)
            val o = try {
                open()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.unauthorized) return
                null
            } catch (_: Exception) {
                null
            }
            when {
                o == null -> {
                    state(PushState.Offline)
                    pause(backoff(fails++))
                }
                // الخدمة متوقفة على الخادم: الفحص كل ربع ساعة حتى تعود
                !o.live || o.ticket.isNullOrEmpty() -> {
                    quietly { check() }
                    state(PushState.Slow)
                    pause(SLOW)
                }
                else -> {
                    val from = now()
                    val opened = listen(o)
                    // خط يُغلق فور فتحه لا يُعاد فتحه بلا توقف
                    if (opened && now() - from > STEADY) {
                        fails = 0
                        state(PushState.Connecting)
                        pause(random.nextLong(600, 3_000))
                    } else {
                        state(PushState.Offline)
                        pause(backoff(fails++))
                    }
                }
            }
        }
    }

    /** يستمع حتى ينقطع الخط. النتيجة: هل فُتح أصلاً */
    private suspend fun listen(o: PushOpen): Boolean = coroutineScope {
        val wait = o.beat * 1000L
        // نبضة فائتة ونصف: الخادم ينبض كل دقيقتين، وقد تتأخر النبضة نصف دقيقة
        patience = wait + wait / 2 + SPARE
        val request = Request.Builder().url(address(o.path)).header("X-Push-Ticket", o.ticket.orEmpty()).header("Accept-Encoding", "identity").build()
        val c = client.readTimeout(patience, TimeUnit.MILLISECONDS).build().newCall(request)
        call = c
        heardAt = now()
        val news = Channel<Unit>(Channel.CONFLATED)
        val reader = launch { for (x in news) quietly { check() } }
        val guard = launch {
            try {
                awaitCancellation()
            } finally {
                c.cancel()
            }
        }
        var opened = false
        try {
            withContext(Dispatchers.IO) {
                c.execute().use { r ->
                    if (!r.isSuccessful) return@use
                    while (true) {
                        val line = r.body.source().readUtf8Line() ?: break
                        val kind = runCatching { AppJson.parseToJsonElement(line).jsonObject.str("t") }.getOrNull() ?: continue
                        heardAt = now()
                        expect(patience)
                        if (kind == "hi") {
                            opened = true
                            state(PushState.Live)
                        }
                        // ومع فتح الخط أيضاً: ما حدث قبله
                        if (kind == "hi" || kind == "new") news.trySend(Unit)
                    }
                }
            }
        } catch (_: IOException) {
            // انقطع: يُفتح من جديد
        } finally {
            heardAt = 0
            call = null
            guard.cancel()
            news.close()
        }
        reader.join()
        opened
    }

    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // يبقى الجديد على الخادم ويصل مع الفحص التالي
        }
    }

    private suspend fun pause(ms: Long) {
        expect(ms + SPARE)
        withTimeoutOrNull(ms) { nudges.receive() }
    }

    /** 5 ثوانٍ ثم الضعف حتى خمس دقائق، متفرقة: عودة الخادم لا تجمع الهواتف كلها في لحظة */
    private fun backoff(fails: Int): Long = (min(PAUSE_MAX, 5_000L shl min(fails, 6)) * random.nextDouble(0.7, 1.0)).toLong()

    companion object {
        const val SLOW = 900_000L
        private const val PAUSE_MAX = 300_000L
        private const val STEADY = 20_000L
        private const val SPARE = 20_000L
    }
}
