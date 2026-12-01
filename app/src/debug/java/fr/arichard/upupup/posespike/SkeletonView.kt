package fr.arichard.upupup.posespike

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import fr.arichard.upupup.R
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.PoseGeometry
import fr.arichard.upupup.mission.pose.PoseMath

/** Draws the detected skeleton over the camera preview. */
class SkeletonView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val accent = ContextCompat.getColor(context, R.color.ring_accent)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        strokeWidth = 6 * density
        strokeCap = Paint.Cap.ROUND
    }
    private val jointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    private val dimAlpha = (255 * 0.4f).toInt()

    private var frame: PoseFrame? = null
    private var imageWidth = 0
    private var imageHeight = 0
    private var mirror = true

    fun show(frame: PoseFrame?, imageWidth: Int, imageHeight: Int, mirror: Boolean) {
        this.frame = frame
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        this.mirror = mirror
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frame = frame ?: return
        if (imageWidth == 0 || imageHeight == 0) return
        fun point(x: Float, y: Float) =
            PoseGeometry.toView(x, y, imageWidth, imageHeight, width, height, mirror)

        for ((from, to) in PoseMath.SKELETON) {
            val a = frame[from] ?: continue
            val b = frame[to] ?: continue
            val visible = minOf(a.inFrameLikelihood, b.inFrameLikelihood) >= PoseMath.MIN_LIKELIHOOD
            linePaint.alpha = if (visible) 255 else dimAlpha
            val (ax, ay) = point(a.x, a.y)
            val (bx, by) = point(b.x, b.y)
            canvas.drawLine(ax, ay, bx, by, linePaint)
        }
        for (landmark in frame.values) {
            jointPaint.alpha =
                if (landmark.inFrameLikelihood >= PoseMath.MIN_LIKELIHOOD) 255 else dimAlpha
            val (x, y) = point(landmark.x, landmark.y)
            canvas.drawCircle(x, y, 6 * density, jointPaint)
        }
    }
}
