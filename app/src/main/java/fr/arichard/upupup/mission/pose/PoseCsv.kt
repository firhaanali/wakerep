package fr.arichard.upupup.mission.pose

/** One recorded pose frame: landmarks only, never image data. */
data class RecordedFrame(
    val timeMs: Long,
    val imageWidth: Int,
    val imageHeight: Int,
    val frame: PoseFrame,
)

/**
 * CSV for pose recordings: a header, then one row per frame with `timeMs,imageWidth,
 * imageHeight` and `x,y,likelihood` per [Joint] in declaration order (empty when absent).
 * Float.toString is locale-independent and round-trips exactly.
 */
object PoseCsv {

    val HEADER: String = (listOf("timeMs", "imageWidth", "imageHeight") +
        Joint.entries.flatMap { j -> listOf("x", "y", "p").map { "${j.name.lowercase()}_$it" } })
        .joinToString(",")

    private val COLUMNS = 3 + Joint.entries.size * 3

    fun format(frames: List<RecordedFrame>): String = buildString {
        append(HEADER).append('\n')
        for (r in frames) {
            append(r.timeMs).append(',').append(r.imageWidth).append(',').append(r.imageHeight)
            for (joint in Joint.entries) {
                val lm = r.frame[joint]
                if (lm == null) append(",,,")
                else append(',').append(lm.x).append(',').append(lm.y).append(',').append(lm.inFrameLikelihood)
            }
            append('\n')
        }
    }

    fun parse(text: String): List<RecordedFrame> =
        text.lineSequence().drop(1).filter { it.isNotBlank() }.map { line ->
            val cells = line.split(',')
            require(cells.size == COLUMNS) { "expected $COLUMNS columns, got ${cells.size}" }
            val frame = Joint.entries.mapIndexedNotNull { i, joint ->
                val base = 3 + i * 3
                if (cells[base].isEmpty()) null
                else joint to PoseLandmark(
                    joint, cells[base].toFloat(), cells[base + 1].toFloat(), cells[base + 2].toFloat()
                )
            }.toMap()
            RecordedFrame(cells[0].toLong(), cells[1].toInt(), cells[2].toInt(), frame)
        }.toList()
}
