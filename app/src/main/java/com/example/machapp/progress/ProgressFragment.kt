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
import androidx.lifecycle.lifecycleScope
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
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import com.example.machapp.services.StepCounterService
import kotlinx.coroutines.launch

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

    // Inyección manual del VM factory
    private val viewModel: ProgressViewModel by viewModels {
        val app = requireActivity().application as MachApp
        ProgressViewModelFactory(app.sessionManager, requireContext().applicationContext)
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
        intent.putExtra(StepCounterService.EXTRA_USER_ID, userId)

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
        }, 0, 1000)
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

            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.textColor = ContextCompat.getColor(context, R.color.md_theme_onSurfaceVariant)
            xAxis.valueFormatter = object : ValueFormatter() {
                private val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
                override fun getFormattedValue(value: Float): String {
                    return sdf.format(Date(value.toLong()))
                }
            }

            axisLeft.textColor = ContextCompat.getColor(context, R.color.md_theme_onSurfaceVariant)
            axisRight.isEnabled = false
            legend.isEnabled = false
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
        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.userHeightCm.collect { height ->
                if (height != null) {
                    binding.etAltura.setText(height.toString())
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.latestWeight.collect { entry ->
                if (entry != null) {
                    binding.tvPesoActual.text = "${df.format(entry.weightKg)} kg"
                } else {
                    binding.tvPesoActual.text = "-- kg"
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.weightChangePercent.collect { percent ->
                val sign = if (percent > 0) "+" else ""
                binding.tvPesoCambio.text = "$sign${df.format(percent)}% " + getString(R.string.progress_chart_label_percent_change)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.totalWeightChange.collect { change ->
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
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.idealWeightRange.collect { rangeStr ->
                binding.tvRangoSaludable.text = rangeStr ?: "-"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.weightHistory.collect { history ->
                updateChart(history)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.bmiValue.collect { bmi ->
                if (bmi != null) {
                    binding.tvIMCValor.text = df.format(bmi)
                } else {
                    binding.tvIMCValor.text = "--"
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.bmiStatus.collect { statusResId ->
                if (statusResId != null) {
                    val statusText = getString(statusResId)
                    binding.tvIMCEstado.text = statusText

                    val color = when (statusResId) {
                        R.string.bmi_status_normal -> Color.parseColor("#4CAF50")
                        R.string.bmi_status_overweight -> Color.parseColor("#FF9800")
                        R.string.bmi_status_obesity -> Color.RED
                        else -> Color.BLUE
                    }
                    binding.tvIMCEstado.background.mutate().setTint(color)

                    binding.tvIMCDescripcion.text = when (statusResId) {
                        R.string.bmi_status_normal -> getString(R.string.progress_bmi_description_normal)
                        else -> getString(R.string.bmi_description_generic, statusText)
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.requiresConfirmation.collect { data ->
                if (data != null) {
                    showWeightConfirmationDialog(data)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.saveSuccess.collect { success ->
                if (success) {
                    Toast.makeText(context, getString(R.string.msg_save_success), Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.stepCount.collect { steps ->
                binding.tvPasosValor.text = steps.toString()
            }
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

class ProgressViewModelFactory(
    private val sessionManager: com.example.machapp.data.SessionManager,
    private val context: android.content.Context
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProgressViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProgressViewModel(sessionManager, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}