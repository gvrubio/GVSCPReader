package com.gv.scpreader

import android.content.Context
import android.util.AttributeSet
import android.webkit.WebView

/** WebView that reports how far through the page the reader is (0..1). */
class ReaderWebView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    WebView(context, attrs) {

    var onScrollFraction: ((Float) -> Unit)? = null

    fun scrollFraction(): Float {
        // Scroll range in view pixels, so pinch-zoom is accounted for.
        val range = computeVerticalScrollRange() - computeVerticalScrollExtent()
        return if (range <= 1) 1f else (scrollY.toFloat() / range).coerceIn(0f, 1f)
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        onScrollFraction?.invoke(scrollFraction())
    }
}
