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
        // Lemuroid-S: the colour icon on a dark tile with a soft glow of the system's colour (as on phones).
        viewHolder.mCardView.mainImageView?.background = systemTileBackground(systemInfo.metaSystem.color())
    }

    private fun systemTileBackground(systemColor: Int): Drawable {
        val glow =
            GradientDrawable().apply {
                gradientType = GradientDrawable.RADIAL_GRADIENT
                colors = intArrayOf(ColorUtils.setAlphaComponent(systemColor, TV_GLOW_ALPHA), Color.TRANSPARENT)
                gradientRadius = cardSize * 0.7f
                setGradientCenter(0.5f, 0.55f)
            }
        return LayerDrawable(arrayOf(ColorDrawable(TV_TILE_COLOR), glow))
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
private const val TV_GLOW_ALPHA = 140

