package fr.arichard.upupup.mission.pose

object PoseGeometry {

    /** Size of the camera image once rotated upright, as ML Kit reports landmarks in. */
    fun uprightSize(width: Int, height: Int, rotationDegrees: Int): Pair<Int, Int> =
        if (rotationDegrees == 90 || rotationDegrees == 270) height to width else width to height

    /**
     * Maps a point of the upright camera image onto a view showing that image with
     * FILL_CENTER (uniform scale-to-cover, centred), like PreviewView's default.
     * [mirror] flips x, as the front-camera preview is mirrored.
     */
    fun toView(
        x: Float, y: Float,
        imageWidth: Int, imageHeight: Int,
        viewWidth: Int, viewHeight: Int,
        mirror: Boolean,
    ): Pair<Float, Float> {
        val scale = maxOf(viewWidth.toFloat() / imageWidth, viewHeight.toFloat() / imageHeight)
        val offsetX = (viewWidth - imageWidth * scale) / 2f
        val offsetY = (viewHeight - imageHeight * scale) / 2f
        val vx = x * scale + offsetX
        val vy = y * scale + offsetY
        return (if (mirror) viewWidth - vx else vx) to vy
    }
}
