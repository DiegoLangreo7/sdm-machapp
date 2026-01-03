package com.example.machapp.workout

import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.machapp.R
import com.google.android.material.button.MaterialButton
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Dialog que muestra un código QR para compartir una rutina.
 * El QR contiene el ID de la rutina con un prefijo identificador.
 */
class QrDisplayDialogFragment : DialogFragment() {

    companion object {
        private const val ARG_WORKOUT_ID = "arg_workout_id"
        private const val ARG_WORKOUT_NAME = "arg_workout_name"
        const val QR_PREFIX = "MACHAPP_WORKOUT:"

        fun newInstance(workoutId: String, workoutName: String): QrDisplayDialogFragment {
            return QrDisplayDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_WORKOUT_ID, workoutId)
                    putString(ARG_WORKOUT_NAME, workoutName)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_qr_display, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val workoutId = arguments?.getString(ARG_WORKOUT_ID) ?: return dismiss()
        val workoutName = arguments?.getString(ARG_WORKOUT_NAME) ?: ""

        val ivQrCode = view.findViewById<ImageView>(R.id.ivQrCode)
        val tvWorkoutName = view.findViewById<TextView>(R.id.tvWorkoutName)
        val btnClose = view.findViewById<MaterialButton>(R.id.btnClose)

        tvWorkoutName.text = workoutName

        // Generar QR con prefijo para identificar que es de MachApp
        val qrContent = "$QR_PREFIX$workoutId"
        val qrBitmap = generateQrCode(qrContent, 512)
        ivQrCode.setImageBitmap(qrBitmap)

        btnClose.setOnClickListener { dismiss() }
    }

    override fun onStart() {
        super.onStart()
        // Hacer el dialog más ancho
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    /**
     * Genera un código QR como Bitmap.
     * @param content El contenido a codificar en el QR
     * @param size El tamaño en píxeles del QR resultante
     * @return Bitmap con el código QR o null si hay error
     */
    private fun generateQrCode(content: String, size: Int): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                size,
                size,
                hints
            )

            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(
                        x, y,
                        if (bitMatrix[x, y]) android.graphics.Color.BLACK
                        else android.graphics.Color.WHITE
                    )
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}