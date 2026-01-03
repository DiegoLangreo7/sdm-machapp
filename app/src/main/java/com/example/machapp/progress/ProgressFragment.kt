package com.example.machapp.progress

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentProgressBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Imports necesarios para el sensor
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import com.example.machapp.services.StepCounterService

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

    // Inyección manual del VM factory
    private val viewModel: ProgressViewModel by viewModels {
        val app = requireActivity().application as MachApp
        ProgressViewModelFactory(app.sessionManager)
    }

    private val df = DecimalFormat("#.0")

    private val sharedPreferences by lazy {
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId() ?: "guest"
        requireActivity().getSharedPreferences("StepCounter_$userId", Context.MODE_PRIVATE)
    }

    // Timer para actualizar la UI periódicamente
    private var updateTimer: java.util.Timer? = null

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d("ProgressFragment", "Permiso de notificaciones concedido")
        } else {
            Toast.makeText(
                context,
                "Sin notificaciones, el contador puede detenerse",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Después de conceder permisos de actividad, pedir notificaciones
            checkNotificationPermission()
            startStepCounterService()
        } else {
            Toast.makeText(context, "Permiso de actividad física denegado", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgressBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupChart()
        setupListeners()
        setupObservers()

        checkAndRequestStepPermission()
    }

    private fun checkAndRequestStepPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val permission = Manifest.permission.ACTIVITY_RECOGNITION
            when {
                ContextCompat.checkSelfPermission(requireContext(), permission) ==
                        PackageManager.PERMISSION_GRANTED -> {
                    checkNotificationPermission()
                    startStepCounterService()
                }
                else -> {
                    requestPermissionLauncher.launch(permission)
                }
            }
        } else {
            checkNotificationPermission()
            startStepCounterService()
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    Log.d("ProgressFragment", "Permiso de notificaciones ya concedido")
                }
                else -> {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun startStepCounterService() {
        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId == null) {
            Log.e("ProgressFragment", "No hay usuario logueado, no se puede iniciar el contador")
            Toast.makeText(context, "Debes iniciar sesión para contar pasos", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(requireContext(), StepCounterService::class.java)
        intent.action = StepCounterService.ACTION_START
        intent.putExtra(StepCounterService.EXTRA_USER_ID, userId) // NUEVO: pasar userId

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }

        Toast.makeText(context, "Contador de pasos activado", Toast.LENGTH_SHORT).show()
        Log.d("ProgressFragment", "Servicio iniciado para usuario: $userId")
    }

    override fun onResume() {
        super.onResume()
        // Actualizar UI desde SharedPreferences
        updateStepsFromPreferences()

        // Actualizar cada segundo mientras está visible
        updateTimer = java.util.Timer()
        updateTimer?.schedule(object : java.util.TimerTask() {
            override fun run() {
                activity?.runOnUiThread {
                    updateStepsFromPreferences()
                }
            }
        }, 0, 1000) // Actualizar cada 1 segundo
    }

    override fun onPause() {
        super.onPause()
        updateTimer?.cancel()
        updateTimer = null
    }

    private fun updateStepsFromPreferences() {
        val steps = sharedPreferences.getInt("current_steps", 0)
        viewModel.updateStepCount(steps)
    }

    private fun setupChart() {
        binding.lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setPinchZoom(true)
            setDrawGridBackground(false)

            // Estética eje X
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.textColor = ContextCompat.getColor(context, R.color.md_theme_onSurfaceVariant)
            xAxis.valueFormatter = object : ValueFormatter() {
                private val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
                override fun getFormattedValue(value: Float): String {
                    return sdf.format(Date(value.toLong()))
                }
            }

            // Estética eje Y
            axisLeft.textColor = ContextCompat.getColor(context, R.color.md_theme_onSurfaceVariant)
            axisRight.isEnabled = false

            // Leyenda
            legend.isEnabled = false

            // Animación
            animateX(1000)
        }
    }

    private fun setupListeners() {
        binding.btnGuardarAltura.setOnClickListener {
            val heightStr = binding.etAltura.text.toString()
            if (heightStr.isNotEmpty()) {
                val height = heightStr.toDoubleOrNull()
                if (height != null && height > 50 && height < 300) {
                    viewModel.saveHeight(height)
                    binding.etAltura.clearFocus()
                } else {
                    Toast.makeText(context, getString(R.string.error_invalid_height), Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnRegistrarPeso.setOnClickListener {
            showAddWeightDialog()
        }
    }

    private fun setupObservers() {
        // Altura
        viewModel.userHeightCm.observe(viewLifecycleOwner) { height ->
            if (height != null) {
                binding.etAltura.setText(height.toString())
            }
        }

        // Peso actual
        viewModel.latestWeight.observe(viewLifecycleOwner) { entry ->
            if (entry != null) {
                binding.tvPesoActual.text = "${df.format(entry.weightKg)} kg"
            } else {
                binding.tvPesoActual.text = "-- kg"
            }
        }

        // Cambio porcentual (mes)
        viewModel.weightChangePercent.observe(viewLifecycleOwner) { percent ->
            val sign = if (percent > 0) "+" else ""
            binding.tvPesoCambio.text = "$sign${df.format(percent)}% este mes"
        }

        // Observar cambio total
        viewModel.totalWeightChange.observe(viewLifecycleOwner) { change ->
            if (change == null || change == 0.0) {
                binding.tvProgresoTotal.text = "-"
                binding.tvProgresoTotal.setTextColor(Color.GRAY)
            } else {
                val prefix = if (change > 0) "+" else ""
                binding.tvProgresoTotal.text = "$prefix${df.format(change)} kg"
                val color = if (change > 0) Color.RED else Color.parseColor("#4CAF50")
                binding.tvProgresoTotal.setTextColor(color)
            }
        }

        // Observar rango ideal
        viewModel.idealWeightRange.observe(viewLifecycleOwner) { rangeStr ->
            binding.tvRangoSaludable.text = rangeStr ?: "-"
        }

        // Historial para gráfica
        viewModel.weightHistory.observe(viewLifecycleOwner) { history ->
            updateChart(history)
        }

        // IMC
        viewModel.bmiValue.observe(viewLifecycleOwner) { bmi ->
            if (bmi != null) {
                binding.tvIMCValor.text = df.format(bmi)
            } else {
                binding.tvIMCValor.text = "--"
            }
        }

        viewModel.bmiStatus.observe(viewLifecycleOwner) { statusRaw ->
            if (statusRaw != null) {
                val statusText = when (statusRaw) {
                    "Peso Normal" -> getString(R.string.bmi_status_normal)
                    "Sobrepeso" -> getString(R.string.bmi_status_overweight)
                    "Obesidad" -> getString(R.string.bmi_status_obesity)
                    "Bajo Peso" -> getString(R.string.bmi_status_underweight)
                    else -> statusRaw
                }

                binding.tvIMCEstado.text = statusText

                val color = when (statusRaw) {
                    "Peso Normal" -> Color.parseColor("#4CAF50")
                    "Sobrepeso" -> Color.parseColor("#FF9800")
                    "Obesidad" -> Color.RED
                    else -> Color.BLUE
                }

                binding.tvIMCEstado.background.mutate().setTint(color)

                binding.tvIMCDescripcion.text = when(statusRaw) {
                    "Peso Normal" -> getString(R.string.progress_bmi_description_normal)
                    else -> getString(R.string.bmi_description_generic, statusText)
                }
            }
        }

        // Observer para solicitud de confirmación de peso
        viewModel.requiresConfirmation.observe(viewLifecycleOwner) { data ->
            if (data != null) {
                showWeightConfirmationDialog(data)
            }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                viewModel.clearMessages()
            }
        }

        viewModel.saveSuccess.observe(viewLifecycleOwner) { success ->
            if (success) {
                Toast.makeText(context, getString(R.string.msg_save_success), Toast.LENGTH_SHORT).show()
                viewModel.clearMessages()
            }
        }

        // Observador de Pasos
        viewModel.stepCount.observe(viewLifecycleOwner) { steps ->
            binding.tvPasosValor.text = steps.toString()
        }
    }

    private fun updateChart(history: List<WeightEntry>) {
        if (history.isEmpty()) {
            binding.lineChart.clear()
            return
        }

        val distinctHistory = history.distinctBy { it.timestamp }
        val entries = distinctHistory.map {
            Entry(it.timestamp.toFloat(), it.weightKg.toFloat())
        }

        val colorPrimary = MaterialColors.getColor(
            requireContext(),
            android.R.attr.colorPrimary,
            Color.BLACK
        )

        val dataSet = LineDataSet(entries, getString(R.string.progress_chart_label_weight))
        dataSet.apply {
            color = colorPrimary
            valueTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onSurface)
            lineWidth = 2f
            setCircleColor(colorPrimary)
            circleRadius = 4f
            setDrawCircleHole(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.HORIZONTAL_BEZIER
            setDrawFilled(true)
            try {
                fillDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.chart_gradient)
            } catch (e: Exception) {
                fillColor = colorPrimary
                fillAlpha = 50
            }
        }

        binding.lineChart.viewPortHandler.setMaximumScaleX(5f)
        val lineData = LineData(dataSet)
        binding.lineChart.data = lineData
        binding.lineChart.invalidate()
    }

    private fun showAddWeightDialog() {
        val input = TextInputEditText(requireContext())
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.hint = getString(R.string.dialog_weight_hint)

        val container = android.widget.FrameLayout(requireContext())
        val params = android.widget.FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.marginStart = 40
        params.marginEnd = 40
        input.layoutParams = params
        container.addView(input)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.progress_log_weight_button))
            .setView(container)
            .setPositiveButton(getString(R.string.common_save)) { _, _ ->
                val weightStr = input.text.toString()
                if (weightStr.isNotEmpty()) {
                    val weight = weightStr.toDoubleOrNull()
                    if (weight != null && weight > 20 && weight < 500) {
                        viewModel.saveNewWeight(weight)
                    } else {
                        Toast.makeText(context, getString(R.string.error_invalid_weight), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /**
     * Muestra un diálogo de confirmación cuando se detecta un cambio de peso brusco
     */
    private fun showWeightConfirmationDialog(data: WeightConfirmationData) {
        val message = getString(
            R.string.dialog_weight_confirmation_message,
            df.format(data.newWeight),
            df.format(data.previousWeight),
            df.format(data.changePercent)
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.dialog_weight_confirmation_title))
            .setMessage(message)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setPositiveButton(getString(R.string.dialog_weight_confirm_yes)) { _, _ ->
                viewModel.confirmAndSaveWeight(data.newWeight)
            }
            .setNegativeButton(getString(R.string.dialog_weight_confirm_no)) { _, _ ->
                viewModel.cancelWeightConfirmation()
            }
            .setCancelable(false)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class ProgressViewModelFactory(private val sessionManager: com.example.machapp.data.SessionManager) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProgressViewModel(sessionManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}