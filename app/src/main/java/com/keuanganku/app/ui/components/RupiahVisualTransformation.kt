package com.keuanganku.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.keuanganku.app.formatting.RupiahFormatter

class RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val formatted = RupiahFormatter.formatDigitsWithDots(original)
        if (original.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val originalToTransformed = IntArray(original.length + 1)
        val transformedToOriginal = IntArray(formatted.length + 1)

        var origIdx = 0
        for (transIdx in formatted.indices) {
            transformedToOriginal[transIdx] = origIdx
            if (formatted[transIdx].isDigit() && origIdx < original.length) {
                originalToTransformed[origIdx] = transIdx
                origIdx++
            }
        }
        originalToTransformed[original.length] = formatted.length
        transformedToOriginal[formatted.length] = original.length

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return originalToTransformed[offset.coerceIn(0, original.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transformedToOriginal[offset.coerceIn(0, formatted.length)]
            }
        }

        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
