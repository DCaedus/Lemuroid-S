package com.swordfish.lemuroid.app.tv.home

import androidx.core.graphics.ColorUtils
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.ColorDrawable
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.leanback.widget.ImageCardView
import androidx.leanback.widget.Presenter
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.systems.MetaSystemInfo

class SystemPresenter(private val cardSize: Int, private val cardPadding: Int) : Presenter() {
    override fun onBindViewHolder(
        viewHolder: Presenter.ViewHolder,
        item: Any?,
    ) {
        val systemInfo = item as MetaSystemInfo
        val context = (viewHolder as ViewHolder).view.context

        viewHolder.mCardView.titleText = context.resources.getString(systemInfo.metaSystem.titleResId)
        viewHolder.mCardView.contentText = context.getString(R.string.system_grid_details, systemInfo.count.toString())
        viewHolder.mCardView.setMainImageDimensions(cardSize, cardSize)
        viewHolder.mCardView.mainImageView?.setImageResource(systemInfo.metaSystem.imageResId)
        viewHolder.mCardView.mainImageView?.setPadding(cardPadding, cardPadding, cardPadding, cardPadding)
        viewHolder.mCardView.setMainImageScaleType(ImageView.ScaleType.FIT_CENTER)
        viewHolder.mCardView.mainImageView?.background = systemTileBackground()
    }

    /** Lemuroid-S: as on phones: a dark tile, a soft light from the top and an accent glow behind the console. */
    private fun systemTileBackground(): Drawable {
        val topLight =
            GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(ColorUtils.setAlphaComponent(Color.WHITE, TV_TOP_LIGHT_ALPHA), Color.TRANSPARENT)
                gradientRadius = cardSize * 0.75f
                setGradientCenter(0.5f, 0f)
            }
        val accentGlow =
            GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(ColorUtils.setAlphaComponent(TV_ACCENT, TV_ACCENT_ALPHA), Color.TRANSPARENT)
                gradientRadius = cardSize * 0.6f
                setGradientCenter(0.5f, 0.5f)
            }
        return LayerDrawable(arrayOf(ColorDrawable(TV_TILE_COLOR), topLight, accentGlow))
    }

    override fun onCreateViewHolder(parent: ViewGroup): Presenter.ViewHolder {
        val cardView = ImageCardView(parent.context)
        cardView.isFocusable = true
        cardView.isFocusableInTouchMode = true
        (cardView.findViewById<View>(androidx.leanback.R.id.content_text) as TextView).setTextColor(Color.LTGRAY)
        return ViewHolder(cardView)
    }

    override fun onUnbindViewHolder(viewHolder: Presenter.ViewHolder) {}

    class ViewHolder(view: ImageCardView) : Presenter.ViewHolder(view) {
        val mCardView: ImageCardView = view
    }
}

private const val TV_TILE_COLOR = 0xFF2B2E35.toInt()
private const val TV_TOP_LIGHT_ALPHA = 34
private const val TV_ACCENT = 0xFF4BB2FF.toInt()
private const val TV_ACCENT_ALPHA = 100

