package com.supakeyboard.neuralkey.ime.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Insets
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.widget.FrameLayout

/**
 * Owns system-bar spacing outside Compose. IME caption/nav insets can arrive after the
 * input view is created, or be consumed by an OEM decor before reaching the input view.
 * Reconcile against the actual window at pre-draw, without waiting for recomposition.
 */
internal open class ImeInsetsHost(context: Context) : FrameLayout(context) {
    private val hostLocation = IntArray(2)
    private val rootLocation = IntArray(2)
    private var isFloatingOverlay = false

    private val beforeDraw = ViewTreeObserver.OnPreDrawListener {
        !reconcileWindowInsets()
    }

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        clipToPadding = true
    }

    fun setFloatingOverlayMode(floating: Boolean) {
        if (isFloatingOverlay == floating) return
        isFloatingOverlay = floating
        val existing = layoutParams
        val targetHeight = if (floating) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT
        if (existing != null) {
            existing.width = ViewGroup.LayoutParams.MATCH_PARENT
            existing.height = targetHeight
            layoutParams = existing
        } else {
            layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, targetHeight)
        }
        // Keep ComposeView child matched using proper FrameLayout.LayoutParams (never plain ViewGroup.LayoutParams)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val childLp = (child.layoutParams as? LayoutParams)
                ?: LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, targetHeight)
            childLp.width = ViewGroup.LayoutParams.MATCH_PARENT
            childLp.height = targetHeight
            child.layoutParams = childLp
        }
        if (floating) {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(0, 0, 0, 0)
        }
        post { refreshInsets() }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (isFloatingOverlay) {
            val maxH = MeasureSpec.getSize(heightMeasureSpec)
            val fallbackH = resources.displayMetrics.heightPixels
            val resolvedH = if (maxH > 0) maxH else fallbackH
            val exactHeightSpec = MeasureSpec.makeMeasureSpec(resolvedH, MeasureSpec.EXACTLY)
            super.onMeasure(widthMeasureSpec, exactHeightSpec)
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (!isFloatingOverlay && (!isLaidOut || rootWindowInsets == null)) {
            applySafePadding(insets.getInsets(SAFE_TYPES))
        }
        invalidate()
        return insets
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(beforeDraw)
        refreshInsets()
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(beforeDraw)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE) refreshInsets()
    }

    fun refreshInsets() {
        requestApplyInsets()
        requestLayout()
    }

    private fun reconcileWindowInsets(): Boolean {
        if (isFloatingOverlay) {
            return applySafePadding(Insets.NONE)
        }
        val root = rootView
        if (!isLaidOut || root.height == 0) return false
        val insets = rootWindowInsets?.getInsets(SAFE_TYPES) ?: return false
        getLocationInWindow(hostLocation)
        root.getLocationInWindow(rootLocation)
        val leftGap = (hostLocation[0] - rootLocation[0]).coerceAtLeast(0)
        val rightGap = (rootLocation[0] + root.width - hostLocation[0] - width).coerceAtLeast(0)
        val bottomGap = (rootLocation[1] + root.height - hostLocation[1] - height).coerceAtLeast(0)
        return applySafePadding(
            Insets.of(
                (insets.left - leftGap).coerceAtLeast(0),
                0,
                (insets.right - rightGap).coerceAtLeast(0),
                (insets.bottom - bottomGap).coerceAtLeast(0)
            )
        )
    }

    private fun applySafePadding(insets: Insets): Boolean {
        if (paddingLeft == insets.left && paddingRight == insets.right &&
            paddingBottom == insets.bottom
        ) return false
        setPadding(insets.left, 0, insets.right, insets.bottom)
        return true
    }

    companion object {
        private val SAFE_TYPES = WindowInsets.Type.navigationBars() or
            WindowInsets.Type.captionBar() or WindowInsets.Type.displayCutout()
    }
}
