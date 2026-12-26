package com.madixnexus.android.core.push

import com.madixnexus.android.core.net.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** الخط المفتوح مع الخادم: يوقظ التطبيق مرة لكل جديد، ويعود وحده بعد كل انقطاع بلا إلحاح */
class PushLineTest {
    /** خادم يمسك الاتصال كما تفعل خدمة الإشعارات: سطور متفرقة في رد واحد لا ينتهي */
    private class Server(var status: String = "200 OK", var greet: Boolean = true) {
        private val socket = ServerSocket(0)
        val port = socket.localPort
        val lines = CopyOnWriteArrayList<Socket>()
        val heads = CopyOnWriteArrayList<String>()

        init {
            Thread {
                val _ = runCatching {
                    while (true) {
                        val s = socket.accept()
                        val reader = s.getInputStream().bufferedReader()
                        heads += generateSequence { reader.readLine()?.takeIf { it.isNotEmpty() } }.joinToString("\n")
                        s.getOutputStream().write("HTTP/1.1 $status\r\nContent-Type: application/x-ndjson\r\nTransfer-Encoding: chunked\r\n\r\n".toByteArray())
                        lines += s
                        if (greet) say("""{"t":"hi","beat":120}""", s) else s.close()
                    }
                }
            }.apply { isDaemon = true }.start()
        }

        fun say(line: String, to: Socket = lines.last()) = to.getOutputStream().run {
            write("${(line.toByteArray().size + 1).toString(16)}\r\n$line\n\r\n".toByteArray())
            flush()
        }

        fun close() {
            socket.close()
            lines.forEach { it.close() }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val server = Server()
    private val checks = AtomicInteger()
    private val opens = AtomicInteger()
    private val states = CopyOnWriteArrayList<PushState>()
    private val waits = CopyOnWriteArrayList<Long>()
    private val clock = AtomicLong(1_000_000)
    @Volatile private var answer: () -> PushOpen = { PushOpen(live = true, ticket = "t${opens.get()}", beat = 120) }

    private val line = PushLine(
        OkHttpClient(), address = { "http://127.0.0.1:${server.port}$it".toHttpUrl() },
        open = { opens.incrementAndGet(); answer() }, check = { checks.incrementAndGet() },
        state = { states += it }, expect = { waits += it }, now = clock::get,
    )

    @After fun close() {
        scope.coroutineContext[Job]!!.cancel()
        server.close()
    }

    private fun until(what: String, ms: Long = 5_000, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!ok() && System.currentTimeMillis() < end) Thread.sleep(5)
        assertTrue(what, ok())
    }

    @Test
    fun wakesOnceForEveryPieceOfNews() = runBlocking {
        val job = scope.launch { line.run() }
        until("live") { states.lastOrNull() == PushState.Live }
        // ما فات قبل فتح الخط يُفحص معه
        until("first check") { checks.get() == 1 }
        val head = server.heads.single()
        assertTrue(head, head.startsWith("GET /api/push/stream HTTP/1.1") && "X-Push-Ticket: t1" in head && "gzip" !in head && "Authorization" !in head)
        server.say("""{"t":"new"}""")
        until("news") { checks.get() == 2 }
        server.say("""{"t":"beat"}""")
        server.say("ليس سطراً مفهوماً")
        server.say("""{"t":"new"}""")
        until("news again") { checks.get() == 3 }
        // المنبّه يتأجل مع كل نبضة إلى ما بعد نبضة فائتة ونصف
        assertEquals(200_000L, waits.last())
        assertEquals(1, opens.get())
        job.cancelAndJoin()
        // إيقاف الإشعارات يغلق الاتصال فعلاً
        until("closed") { runCatching { server.lines.last().getInputStream().read() == -1 }.getOrDefault(true) }
    }

    @Test
    fun comesBackAfterALongLineIsCut() {
        scope.launch { line.run() }
        until("live") { states.lastOrNull() == PushState.Live }
        until("first check") { checks.get() == 1 }
        clock.addAndGet(60_000)
        server.lines.last().close()
        until("second line") { opens.get() == 2 && states.last() == PushState.Live }
        until("what was missed") { checks.get() == 2 }
        assertFalse(PushState.Offline in states)
    }

    @Test
    fun aLineThatClosesAtOnceIsNotHammered() {
        server.greet = false
        scope.launch { line.run() }
        until("offline") { states.lastOrNull() == PushState.Offline }
        Thread.sleep(1_500)
        assertEquals(1, opens.get())
        // عادت الشبكة: لا ينتظر دوره
        line.poke()
        until("tries at once", 1_000) { opens.get() == 2 }
    }

    @Test
    fun refusedTicketAsksForANewOne() {
        server.status = "401 Unauthorized"
        server.greet = false
        scope.launch { line.run() }
        until("offline") { states.lastOrNull() == PushState.Offline }
        server.status = "200 OK"
        server.greet = true
        line.poke()
        until("live with the second") { states.last() == PushState.Live && "X-Push-Ticket: t2" in server.heads.last() }
    }

    @Test
    fun aSilentDeadLineIsReplaced() {
        scope.launch { line.run() }
        until("live") { states.lastOrNull() == PushState.Live }
        // نبضة في موعدها: المنبّه لا يغيّر شيئاً
        clock.addAndGet(150_000)
        server.say("""{"t":"beat"}""")
        Thread.sleep(200)
        line.poke()
        Thread.sleep(300)
        assertEquals(1, opens.get())
        clock.addAndGet(201_000)
        line.poke()
        until("a new line", 5_000) { opens.get() == 2 && states.last() == PushState.Live }
    }

    @Test
    fun movingToAnotherNetworkReopensAtOnce() {
        scope.launch { line.run() }
        until("live") { states.lastOrNull() == PushState.Live }
        line.moved()
        until("reopened", 1_500) { opens.get() == 2 && states.last() == PushState.Live }
    }

    @Test
    fun withoutTheServiceItChecksAndWaits() {
        answer = { PushOpen(live = false) }
        scope.launch { line.run() }
        until("slow") { states.lastOrNull() == PushState.Slow }
        assertEquals(1, checks.get())
        assertEquals(PushLine.SLOW + 20_000, waits.last())
        assertTrue(server.heads.isEmpty())
    }

    @Test
    fun stopsWhenTheSessionIsRefused() {
        answer = { throw ApiException(401, "انتهت الجلسة") }
        val job = scope.launch { line.run() }
        until("ended") { job.isCompleted }
        assertEquals(1, opens.get())
    }

    @Test
    fun quietHoursMayCrossMidnight() {
        val night = PushPrefs(quiet = true, quietFrom = 23 * 60, quietTo = 7 * 60)
        assertTrue(night.hushed(23 * 60) && night.hushed(0) && night.hushed(6 * 60 + 59))
        assertFalse(night.hushed(7 * 60) || night.hushed(12 * 60) || night.hushed(22 * 60 + 59))
        val noon = PushPrefs(quiet = true, quietFrom = 13 * 60, quietTo = 15 * 60)
        assertTrue(noon.hushed(14 * 60))
        assertFalse(noon.hushed(15 * 60) || noon.hushed(0))
        assertFalse(night.copy(quiet = false).hushed(0))
        assertFalse(night.copy(quietTo = 23 * 60).hushed(23 * 60))
    }
}
