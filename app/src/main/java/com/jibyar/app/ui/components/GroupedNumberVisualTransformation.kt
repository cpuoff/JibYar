package com.jibyar.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.jibyar.app.core.AmountFormatting

/**
 * VisualTransformation قالب‌بندی سه‌رقمی با کاما (نسخه‌ی 1.6.1).
 * متن پایه (state) بدون کاماست (مثلاً "1250.05") و نمایش آن "1,250.05" است؛
 * نگاشت مکان‌نما (OffsetMapping) طوری ساخته می‌شود که تایپ/حذف در هر جای عدد درست کار کند.
 */
class GroupedNumberVisualTransformation(private val allowDecimal: Boolean = true) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val grouped = AmountFormatting.group(original)
        if (grouped == original) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val mapping = GroupedOffsetMapping(original, grouped)
        return TransformedText(AnnotatedString(grouped), mapping)
    }

    override fun equals(other: Any?): Boolean =
        other is GroupedNumberVisualTransformation && other.allowDecimal == allowDecimal

    override fun hashCode(): Int = allowDecimal.hashCode()
}

/** نگاشت دقیق مکان‌نما بین متن بدون کاما و متن کاماگذاری‌شده */
class GroupedOffsetMapping(original: String, grouped: String) : OffsetMapping {

    private val origLen = original.length
    private val transLen = grouped.length

    // for each original boundary i (0..origLen): transformed index
    private val origToTrans = IntArray(origLen + 1)
    // for each transformed boundary t (0..transLen): original index
    private val transToOrig = IntArray(transLen + 1)

    init {
        var i = 0 // index in original
        var t = 0 // index in grouped
        // negative sign / digits before dot: comma inserts happen before some original indices
        val firstDigit = original.indexOfFirst { it.isDigit() }
        if (firstDigit >= 0) {
            // Walk through each character of grouped and align with original
            var oi = 0
            while (t < transLen) {
                val gc = grouped[t]
                if (oi < origLen && gc == original[oi]) {
                    origToTrans[oi] = t
                    transToOrig[t] = oi
                    t++
                    oi++
                } else {
                    // inserted comma: belongs to boundary of the next original char
                    transToOrig[t] = oi
                    t++
                    transToOrig[t] = oi
                }
            }
            origToTrans[origLen] = transLen
            transToOrig[transLen] = origLen
        } else {
            for (k in 0..origLen) origToTrans[k] = k.coerceAtMost(transLen)
            for (k in 0..transLen) transToOrig[k] = k.coerceAtMost(origLen)
        }
        // ensure endpoints and monotonic safety
        origToTrans[0] = 0
        origToTrans[origLen] = transLen
        transToOrig[0] = 0
        transToOrig[transLen] = origLen
    }

    override fun originalToTransformed(offset: Int): Int =
        origToTrans[offset.coerceIn(0, origLen)]

    override fun transformedToOriginal(offset: Int): Int =
        transToOrig[offset.coerceIn(0, transLen)]
}
