package com.example.machapp.progress

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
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
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.android.material.color.MaterialColors
import com.google.android.material.R as MaterialR

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProgressViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        ProgressViewModelFactory(
            app.database.userDao(),
            app.database.weightEntryDao(),
            app.sessionManager
        )
    }

    // Formateadores para la UI
    private val df = DecimalFormat("#.0")
    private val dfPercent = DecimalFormat("#.0'%'")
    private val dfDate = SimpleDateFormat("d/M", Locale.getDefault())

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

        // Cargar datos (esto ahora se hace en el init del ViewModel, pero
        // se puede dejar por si queremos recargar al volver a la pantalla)
        // viewModel.loadAllData()
    }

    private fun setupListeners() {
        // Guardar al perder el foco
        binding.etAltura.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                viewModel.saveHeight(binding.etAltura.text.toString())
            }
        }
        // Guardar al pulsar "Intro" (actionDone)
        binding.etAltura.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                viewModel.saveHeight(v.text.toString())
                v.clearFocus()
                true
            } else {
                false
            }
        }

        // Ídem para el peso
        binding.etPeso.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                viewModel.saveNewWeight(binding.etPeso.text.toString())
            }
        }
        binding.etPeso.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                viewModel.saveNewWeight(v.text.toString())
                v.clearFocus()
                // Limpiamos el campo después de guardar
                v.text = ""
                true
            } else {
                false
            }
        }
    }

    private fun setupObservers() {
        // Observar altura
        viewModel.userHeightCm.observe(viewLifecycleOwner) { height ->
            if (height != null && !binding.etAltura.isFocused) {
                binding.etAltura.setText(df.format(height))
            }
        }

        // Observar último peso
        viewModel.latestWeight.observe(viewLifecycleOwner) { latest ->
            binding.tvPesoActual.text = if (latest != null) {
                getString(R.string.progress_weight_format_kg, df.format(latest.weightKg))
            } else {
                getString(R.string.progress_weight_empty)
            }
            // No actualizamos etPeso, ya que es un campo de *entrada*
        }

        // Observar cambio de peso
        viewModel.weightChangePercent.observe(viewLifecycleOwner) { percent ->
            if (percent == null || percent == 0.0) {
                binding.tvPesoCambio.text = getString(R.string.progress_weight_change_label)
                binding.tvPesoCambio.setTextColor(
                    MaterialColors.getColor(requireContext(), MaterialR.attr.colorOnSurfaceVariant, Color.DKGRAY)
                )
            } else {
                val prefix = if (percent > 0) "+" else ""

                val formattedValue = "${prefix}${dfPercent.format(percent)}"

                binding.tvPesoCambio.text = getString(R.string.progress_weight_change_with_value, formattedValue)
            }
        }

        // Observar historial de peso (para la gráfica)
        viewModel.weightHistory.observe(viewLifecycleOwner) { history ->
            updateChart(history)
        }

        // Observar estado del IMC
        // Observar estado del IMC (CÓDIGO CORREGIDO)
        viewModel.bmiStatus.observe(viewLifecycleOwner) { status ->
            binding.tvIcm.text = if (status.bmi != null) df.format(status.bmi) else getString(R.string.progress_bmi_empty)
            // Usamos getString() para convertir el ID (status.labelResId) en texto
            binding.tvIcmLabel.text = getString(status.labelResId)
            binding.pbIcm.progress = status.progress
        }
    }

    private fun setupChart() {
        // Obtenemos los colores del tema
        val colorOnSurface = MaterialColors.getColor(requireContext(), MaterialR.attr.colorOnSurface, Color.BLACK)
        var gridColor = MaterialColors.getColor(requireContext(), MaterialR.attr.colorOnSurfaceVariant, Color.GRAY)
        // Hacemos la rejilla más sutil
        gridColor = Color.argb(80, Color.red(gridColor), Color.green(gridColor), Color.blue(gridColor))

        binding.lineChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
            setDrawGridBackground(false)
            setPinchZoom(true)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = colorOnSurface // Aplicar color de tema
                // Formateador para mostrar fechas
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        // El 'value' aquí es el timestamp en milisegundos
                        return dfDate.format(Date(value.toLong()))
                    }
                }
            }
            axisLeft.apply {
                setDrawGridLines(true)
                this.gridColor = gridColor // Aplicar color de rejilla sutil
                // Poner el eje Y en el interior
                setDrawLabels(false)
                setDrawAxisLine(false)
            }
            axisRight.isEnabled = false
        }
    }

    private fun updateChart(history: List<WeightEntry>) {
        if (history.isEmpty()) {
            binding.lineChart.clear()
            binding.lineChart.invalidate()
            return
        }

        // Obtenemos los colores del tema
        val colorPrimary = MaterialColors.getColor(requireContext(), android.R.attr.colorPrimary, Color.BLUE)
        val colorOnPrimary = MaterialColors.getColor(requireContext(), MaterialR.attr.colorOnPrimary, Color.WHITE)


        // Convierte List<WeightEntry> en List<Entry>
        val entries = history.map {
            // Usamos el timestamp como valor X
            Entry(it.timestamp.toFloat(), it.weightKg.toFloat())
        }

        val dataSet = LineDataSet(entries, getString(R.string.progress_chart_label_weight))
        dataSet.apply {
            color = colorPrimary // Color de tema
            valueTextColor = colorOnPrimary // Color de tema
            valueTextSize = 10f
            setDrawValues(false) // No mostrar "0.0" en cada punto
            setDrawCircles(true)
            setCircleColor(colorOnPrimary) // Color de tema
            circleHoleColor = colorPrimary // Color de tema
            circleRadius = 4f
            circleHoleRadius = 2f
            lineWidth = 2.5f
            mode = LineDataSet.Mode.CUBIC_BEZIER // Línea suavizada
            // Relleno degradado azul
            setDrawFilled(true)
            fillDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.chart_gradient)
        }

        val lineData = LineData(dataSet)
        binding.lineChart.data = lineData
        binding.lineChart.invalidate() // Refrescar gráfica
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}