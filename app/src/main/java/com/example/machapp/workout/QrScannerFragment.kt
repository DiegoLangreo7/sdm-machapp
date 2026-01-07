package com.example.machapp.workout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.launch

/**
 * Fragment que utiliza la cámara para escanear códigos QR de rutinas.
 * Al detectar un QR válido, copia la rutina al usuario actual.
 */
class QrScannerFragment : Fragment() {

    private lateinit var previewView: PreviewView
    private lateinit var progressLoading: CircularProgressIndicator
    private lateinit var tvLoadingMessage: TextView

    private lateinit var cameraExecutor: ExecutorService
    private var isProcessing = false

    private val viewModel: WorkOutViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        WorkOutModelFactory(app.sessionManager)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(
                requireContext(),
                R.string.qr_camera_permission_required,
                Toast.LENGTH_LONG
            ).show()
            findNavController().popBackStack()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_qr_scanner, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        previewView = view.findViewById(R.id.previewView)
        progressLoading = view.findViewById(R.id.progressLoading)
        tvLoadingMessage = view.findViewById(R.id.tvLoadingMessage)

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Observar resultado de la copia usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.copyResult.collect { result ->
                hideLoading()
                when (result) {
                    is CopyResult.Success -> {
                        Toast.makeText(requireContext(), R.string.qr_copy_success, Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                    is CopyResult.Error -> {
                        Toast.makeText(requireContext(), result.message, Toast.LENGTH_SHORT).show()
                        isProcessing = false
                    }
                    is CopyResult.AlreadyOwned -> {
                        Toast.makeText(requireContext(), R.string.qr_already_owned, Toast.LENGTH_SHORT).show()
                        isProcessing = false
                    }
                    is CopyResult.NotFound -> {
                        Toast.makeText(requireContext(), R.string.qr_routine_not_found, Toast.LENGTH_SHORT).show()
                        isProcessing = false
                    }
                }
            }
        }

        checkCameraPermission()
    }

    private fun checkCameraPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                startCamera()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, QrCodeAnalyzer { qrContent ->
                        handleQrCode(qrContent)
                    })
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun handleQrCode(content: String) {
        if (isProcessing) return

        requireActivity().runOnUiThread {
            if (!content.startsWith(QrDisplayDialogFragment.QR_PREFIX)) {
                Toast.makeText(requireContext(), R.string.qr_invalid_code, Toast.LENGTH_SHORT).show()
                return@runOnUiThread
            }

            isProcessing = true
            val workoutId = content.removePrefix(QrDisplayDialogFragment.QR_PREFIX)

            showLoading()
            viewModel.copyWorkoutFromQr(workoutId)
        }
    }

    private fun showLoading() {
        progressLoading.visibility = View.VISIBLE
        tvLoadingMessage.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        progressLoading.visibility = View.GONE
        tvLoadingMessage.visibility = View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraExecutor.shutdown()
    }

    /**
     * Analizador de imágenes para detectar códigos QR usando ML Kit.
     * Procesa cada frame de la cámara buscando códigos QR.
     */
    private inner class QrCodeAnalyzer(
        private val onQrDetected: (String) -> Unit
    ) : ImageAnalysis.Analyzer {

        private val scanner = BarcodeScanning.getClient()

        @OptIn(ExperimentalGetImage::class)
        override fun analyze(imageProxy: ImageProxy) {
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                val image = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.imageInfo.rotationDegrees
                )

                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        for (barcode in barcodes) {
                            if (barcode.format == Barcode.FORMAT_QR_CODE) {
                                barcode.rawValue?.let { content ->
                                    onQrDetected(content)
                                }
                            }
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            } else {
                imageProxy.close()
            }
        }
    }
}