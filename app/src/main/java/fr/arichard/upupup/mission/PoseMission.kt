package fr.arichard.upupup.mission

import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import fr.arichard.upupup.mission.pose.FrameStatus
import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.PoseLandmark
import fr.arichard.upupup.mission.pose.RepCounter
import fr.arichard.upupup.mission.pose.SquatClassifier
import java.util.concurrent.Executors
import com.google.mlkit.vision.pose.PoseLandmark as MlKitLandmark

/**
 * Squat mission engine: front camera + on-device ML Kit pose detection + [RepCounter].
 * Landmarks arrive in [previewView] coordinates (CameraX handles rotation, mirroring and
 * crop), so the skeleton can be drawn 1:1. Frames stay in memory only.
 *
 * [onFrame] and [onFailure] run on the main thread. [onFailure] means the camera cannot
 * be used; the caller falls back to another mission.
 */
class PoseMission(
    private val activity: AppCompatActivity,
    private val previewView: PreviewView,
    private val onFrame: (frame: PoseFrame, width: Int, height: Int, status: FrameStatus, reps: Int) -> Unit,
    private val onFailure: (Throwable) -> Unit,
) {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build()
    )
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val mainExecutor = ContextCompat.getMainExecutor(activity)
    private val controller = LifecycleCameraController(activity)
    private val counter = RepCounter(SquatClassifier())
    private var consecutiveFailures = 0
    private var closed = false

    fun start() {
        controller.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        controller.imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        controller.imageAnalysisResolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()
        controller.setImageAnalysisAnalyzer(
            analysisExecutor,
            MlKitAnalyzer(
                listOf(detector), ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED, mainExecutor
            ) { result ->
                if (closed) return@MlKitAnalyzer
                val pose = result.getValue(detector)
                if (pose == null) onDetectionFailed(result.getThrowable(detector))
                else onPose(pose)
            }
        )
        previewView.controller = controller
        controller.initializationFuture.addListener({
            if (closed) return@addListener
            try {
                controller.initializationFuture.get()
                if (!controller.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    fail(IllegalStateException("no front camera"))
                    return@addListener
                }
                controller.bindToLifecycle(activity)
                controller.cameraInfo?.cameraState?.observe(activity) { state ->
                    if (state.error?.type == CameraState.ErrorType.CRITICAL) {
                        fail(IllegalStateException("camera error ${state.error?.code}"))
                    }
                }
            } catch (e: Exception) {
                fail(e)
            }
        }, mainExecutor)
    }

    /**
     * Never throws: a crash here would take the alarm service down with the ring screen.
     * Unbind first: clearing the analyzer on a still-bound controller makes CameraX
     * rebind the camera, which can throw on the main thread.
     */
    fun close() {
        if (closed) return
        closed = true
        runCatching { controller.unbind() }.onFailure { log("unbind", it) }
        runCatching { controller.clearImageAnalysisAnalyzer() }.onFailure { log("clear", it) }
        runCatching { detector.close() }.onFailure { log("detector", it) }
        analysisExecutor.shutdown()
    }

    private fun log(step: String, error: Throwable) =
        Log.w(TAG, "close $step: ${error.javaClass.simpleName}: ${error.message}")

    private fun onPose(pose: Pose) {
        consecutiveFailures = 0
        val frame = toFrame(pose)
        val width = previewView.width
        val height = previewView.height
        if (width == 0 || height == 0) return
        val status = counter.onFrame(frame, height, SystemClock.elapsedRealtime())
        onFrame(frame, width, height, status, counter.reps)
    }

    /** One failed frame is noise; a long run of them means detection is not working. */
    private fun onDetectionFailed(error: Throwable?) {
        if (error != null) Log.w(TAG, "${error.javaClass.simpleName}: ${error.message}")
        if (++consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
            fail(error ?: IllegalStateException("pose detection keeps failing"))
        }
    }

    private fun fail(error: Throwable) {
        if (closed) return
        Log.w(TAG, "camera mission unavailable: ${error.javaClass.simpleName}: ${error.message}")
        close()
        onFailure(error)
    }

    private fun toFrame(pose: Pose): PoseFrame =
        JOINTS.mapNotNull { (joint, type) ->
            pose.getPoseLandmark(type)?.let {
                joint to PoseLandmark(joint, it.position.x, it.position.y, it.inFrameLikelihood)
            }
        }.toMap()

    private companion object {
        const val TAG = "PoseMission"
        const val MAX_CONSECUTIVE_FAILURES = 30

        val JOINTS = listOf(
            Joint.LEFT_SHOULDER to MlKitLandmark.LEFT_SHOULDER,
            Joint.RIGHT_SHOULDER to MlKitLandmark.RIGHT_SHOULDER,
            Joint.LEFT_ELBOW to MlKitLandmark.LEFT_ELBOW,
            Joint.RIGHT_ELBOW to MlKitLandmark.RIGHT_ELBOW,
            Joint.LEFT_WRIST to MlKitLandmark.LEFT_WRIST,
            Joint.RIGHT_WRIST to MlKitLandmark.RIGHT_WRIST,
            Joint.LEFT_HIP to MlKitLandmark.LEFT_HIP,
            Joint.RIGHT_HIP to MlKitLandmark.RIGHT_HIP,
            Joint.LEFT_KNEE to MlKitLandmark.LEFT_KNEE,
            Joint.RIGHT_KNEE to MlKitLandmark.RIGHT_KNEE,
            Joint.LEFT_ANKLE to MlKitLandmark.LEFT_ANKLE,
            Joint.RIGHT_ANKLE to MlKitLandmark.RIGHT_ANKLE,
        )
    }
}
