package com.madixnexus.desktop.ui.shots

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.TextLayoutResult
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

// ما يُفحص في كل صورة من نصوصها المرسومة فعلاً: التداخل، والكلام المقطوع، والكلمات المكسورة

/**
 * نصّان مرسومان فوق بعضهما. ما يمر تحت شريط ثابت أو قائمة مفتوحة فوقه ليس تداخلاً: يُقارن ما في منطقة التمرير نفسها وحده،
 * وما هو خارجها كلها (الرأس والشريط السفلي) مع بعضه. والحقل نفسه عقدة تشمل عنوانه، فلا يُحسب.
 */
internal fun SemanticsNodeInteractionsProvider.overlaps(): List<String> {
    val nodes = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
    val top = nodes.lastOrNull()?.root
    fun area(n: SemanticsNode): Int = generateSequence(n.parent) { it.parent }.firstOrNull {
        SemanticsProperties.VerticalScrollAxisRange in it.config || SemanticsProperties.HorizontalScrollAxisRange in it.config || SemanticsProperties.PaneTitle in it.config
    }?.id ?: -1
    // القائمة الجانبية المغلقة خارج الشاشة، ونصوصها تتجمع عند حافتها
    val wide = 0f..<(top?.let { r -> onAllNodes(isRoot()).fetchSemanticsNodes().firstOrNull { it.root === r } }?.size?.width?.toFloat() ?: 0f)
    // ما تغطيه بطاقة أمامه كله، كبطاقات الرزمة الخلفية
    fun covered(n: SemanticsNode) = generateSequence(n) { it.parent }.any { SemanticsProperties.HideFromAccessibility in it.config }
    val seen = nodes.filter { it.root === top && !covered(it) && SemanticsProperties.EditableText !in it.config && it.positionInRoot.x in wide && it.boundsInRoot.width > 2f && it.boundsInRoot.height > 2f }.map { n ->
        val out = mutableListOf<TextLayoutResult>()
        val _ = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
        Triple(n, area(n), out.firstOrNull()?.layoutInput?.text?.text.orEmpty())
    }.filter { it.third.isNotBlank() }
    return seen.flatMapIndexed { i, (a, where, text) ->
        seen.drop(i + 1).filter { (b, other, _) ->
            val over = a.boundsInRoot.intersect(b.boundsInRoot)
            where == other && over.width > 3f && over.height > 0.3f * minOf(a.boundsInRoot.height, b.boundsInRoot.height)
        }.map { "$text فوق ${it.third}" }
    }
}

internal fun SemanticsNodeInteractionsProvider.texts(): List<TextLayoutResult> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .mapNotNull { node ->
            val out = mutableListOf<TextLayoutResult>()
            val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
            out.firstOrNull()
        }

/** المنقوط، والمقطوع بلا نقاط لأن سطوره أكثر من المسموح */
internal fun cutOff(r: TextLayoutResult) = r.didOverflowHeight || (0 until r.lineCount).any { r.isLineEllipsized(it) }

/** كلمة انقسمت بين سطرين لأن مكانها أضيق منها */
internal fun brokenWord(r: TextLayoutResult): String? {
    val text = r.layoutInput.text.text
    val at = (0 until r.lineCount - 1).map { r.getLineEnd(it) }.firstOrNull { it in 1 until text.length && text[it - 1].isLetter() && text[it].isLetter() } ?: return null
    return "${text.take(at)}|${text.drop(at)}"
}
