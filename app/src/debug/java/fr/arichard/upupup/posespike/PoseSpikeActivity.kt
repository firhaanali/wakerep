package fr.arichard.upupup.posespike

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Size
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import fr.arichard.upupup.R
import fr.arichard.upupup.databinding.ActivityPoseSpikeBinding
import fr.arichard.upupup.mission.pose.FpsMeter
import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.PoseGeometry
import fr.arichard.upupup.mission.pose.PoseLandmark
import fr.arichard.upupup.mission.pose.PoseMath
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.google.mlkit.vision.pose.PoseLandmark as MlKitLandmark

/**
 * M1 spike (debug build only): front camera + ML Kit pose detection with a skeleton
 * overlay and an fps / knee-angle / visibility HUD. Frames stay in memory only.
 */
class PoseSpikeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPoseSpikeBinding
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val detector: PoseDetector = PoseDetection.getClient(
        PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build()
    )
    private val fpsMeter = FpsMeter()

    private val requestCamera =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else showPermissionNeeded()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPoseSpikeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestCamera.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        detector.close()
        executor.shutdown()
    }

    private fun showPermissionNeeded() {
        binding.message.visibility = View.VISIBLE
        binding.hud.visibility = View.GONE
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            if (isDestroyed) return@addListener
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = binding.preview.surfaceProvider
            }
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, ::analyze) }
            provider.unbindAll()
            provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(this))
    }

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun analyze(proxy: ImageProxy) {
        val media = proxy.image
        if (media == null) {
            proxy.close()
            return
        }
        val rotation = proxy.imageInfo.rotationDegrees
        val (uprightWidth, uprightHeight) =
            PoseGeometry.uprightSize(proxy.width, proxy.height, rotation)
        val started = SystemClock.elapsedRealtime()
        detector.process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener(ContextCompat.getMainExecutor(this)) { pose ->
                if (isDestroyed) return@addOnSuccessListener
                val latency = SystemClock.elapsedRealtime() - started
                onPose(toFrame(pose), uprightWidth, uprightHeight, latency)
            }
            // Close on the completing thread, not main: the next frame must not wait for UI work.
            .addOnCompleteListener(Executor { it.run() }) { proxy.close() }
    }

    private fun onPose(frame: PoseFrame, width: Int, height: Int, latencyMs: Long) {
        fpsMeter.onFrame(SystemClock.elapsedRealtime())
        binding.skeleton.show(frame.ifEmpty { null }, width, height, mirror = true)
        binding.hud.text = getString(
            R.string.pose_hud,
            fpsMeter.fps,
            latencyMs.toInt(),
            angleText(PoseMath.kneeAngle(frame, left = true)),
            angleText(PoseMath.kneeAngle(frame, left = false)),
            visibilityText(frame, PoseMath.SQUAT_JOINTS),
            visibilityText(frame, PoseMath.JUMPING_JACK_JOINTS),
        )
    }

    private fun angleText(angle: Float?): String =
        angle?.let { String.format(Locale.US, "%.0f°", it) } ?: getString(R.string.pose_no_angle)

    private fun visibilityText(frame: PoseFrame, required: Set<Joint>): String {
        val missing = PoseMath.missingJoints(frame, required)
        return if (missing.isEmpty()) getString(R.string.pose_all_visible)
        else getString(
            R.string.pose_missing,
            missing.joinToString(", ") { it.name.lowercase(Locale.US).replace('_', ' ') }
        )
    }

    private fun toFrame(pose: Pose): PoseFrame =
        JOINTS.mapNotNull { (joint, type) ->
            pose.getPoseLandmark(type)?.let {
                joint to PoseLandmark(joint, it.position.x, it.position.y, it.inFrameLikelihood)
            }
        }.toMap()

    private companion object {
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
