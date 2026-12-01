package fr.arichard.upupup.mission.pose

/** Body joints the pose missions use (a subset of ML Kit's 33 landmarks). */
enum class Joint {
    LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_ELBOW, RIGHT_ELBOW, LEFT_WRIST, RIGHT_WRIST,
    LEFT_HIP, RIGHT_HIP, LEFT_KNEE, RIGHT_KNEE, LEFT_ANKLE, RIGHT_ANKLE,
}

/** One detected joint, in pixels of the upright camera image. */
data class PoseLandmark(val joint: Joint, val x: Float, val y: Float, val inFrameLikelihood: Float)

typealias PoseFrame = Map<Joint, PoseLandmark>
