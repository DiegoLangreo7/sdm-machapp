package com.example.machapp.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

class CalendarFragment : Fragment() {

    private lateinit var headerContainer: LinearLayout
    private lateinit var tvHeaderText: TextView
    private lateinit var ivHeaderIcon: ImageView
    private lateinit var tvSelectedDate: TextView
    private lateinit var btnPrevDay: ImageButton
    private lateinit var btnNextDay: ImageButton
    private lateinit var rvExercises: RecyclerView
    private lateinit var emptyStateView: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvProgressLabel: TextView
    private lateinit var ivDayCompleted: ImageView
    private lateinit var progressContainer: LinearLayout

    private var selectedDayMillis: Long = System.currentTimeMillis()
    private var userId: String? = null

    // Lista completa de ejercicios cargada
    private var allExercises: List<Exercise> = emptyList()
    private var activeWorkout: WorkOut? = null

    private val viewModel: CalendarViewModel by viewModels()

    // Instancia del adapter (se recreará al cambiar fecha para simplificar actualización de keys)
    private var adapter: ExerciseChallengeAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_calendar, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Bind Views
        headerContainer = view.findViewById(R.id.tvHeader)
        tvHeaderText = view.findViewById(R.id.tvHeaderText)
        ivHeaderIcon = view.findViewById(R.id.ivHeaderIcon)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        btnPrevDay = view.findViewById(R.id.btnPrevDay)
        btnNextDay = view.findViewById(R.id.btnNextDay)
        rvExercises = view.findViewById(R.id.rvExercises)
        emptyStateView = view.findViewById(R.id.emptyStateView)
        progressBar = view.findViewById(R.id.progressBar)
        tvProgressLabel = view.findViewById(R.id.tvProgressLabel)
        ivDayCompleted = view.findViewById(R.id.ivDayCompleted)
        progressContainer = view.findViewById(R.id.progressContainer)

        // Setup RecyclerView
        rvExercises.layoutManager = LinearLayoutManager(requireContext())
        // Optimizaciones de RecyclerView
        rvExercises.setHasFixedSize(true)

        val app = requireActivity().application as MachApp
        userId = app.sessionManager.getUserId()

        updateSelectedDateLabel()

        // Navegación Fechas
        btnPrevDay.setOnClickListener { changeDay(-1) }
        btnNextDay.setOnClickListener { changeDay(1) }

        headerContainer.setOnClickListener {
            if (activeWorkout != null) {
                // Si hay rutina activa, ir a los detalles
                val args = Bundle().apply { putParcelable("arg_workout", activeWorkout) }
                findNavController().navigate(R.id.workOutDetailsFragment, args)
            } else {
                // Si no hay rutina activa, ir al fragmento de rutinas para elegir una
                findNavController().navigate(R.id.workOutFragment)
            }
        }

        userId?.let { viewModel.loadForUser(it) }

        observeViewModel()
    }


    private fun observeViewModel() {
        // Observar usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.activeWorkout.collect { workout ->
                activeWorkout = workout
                if (workout != null) {
                    tvHeaderText.text = getString(R.string.calendar_header_active, workout.workOutName)
                    ivHeaderIcon.visibility = View.VISIBLE
                } else {
                    tvHeaderText.text = getString(R.string.calendar_header_inactive)
                    ivHeaderIcon.visibility = View.VISIBLE
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.exercises.collect {
                allExercises = it
                refreshDayData()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.doneMap.collect { doneMap ->
                if (adapter != null) {
                    setupAdapter(doneMap)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.progressData.collect { progressData ->
                updateProgressUI(progressData)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.dayCompletedEvent.collect {
                TrainingNotificationHelper.showTrainingCompleted(requireContext())
            }
        }

    }

    private fun changeDay(offset: Int) {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
        cal.add(Calendar.DAY_OF_YEAR, offset)
        selectedDayMillis = cal.timeInMillis

        updateSelectedDateLabel()
        refreshDayData()
    }

    private fun refreshDayData() {
        val dateKey = dateKey(selectedDayMillis)
        val dayCode = getDayCode(selectedDayMillis)

        viewModel.setCurrentDayCode(dayCode)

        userId?.let { viewModel.loadDoneStatus(it, dateKey) }

        val todaysExercises = allExercises.filter { it.dayCode.equals(dayCode, true) }

        updateUI(todaysExercises)
    }

    private fun updateUI(exercises: List<Exercise>) {
        if (exercises.isEmpty()) {
            rvExercises.visibility = View.GONE
            emptyStateView.visibility = View.VISIBLE
            progressContainer.visibility = View.GONE
        } else {
            rvExercises.visibility = View.VISIBLE
            emptyStateView.visibility = View.GONE
            progressContainer.visibility = View.VISIBLE

            // Usar el valor actual de doneMap del viewModel
            viewLifecycleOwner.lifecycleScope.launch {
                val currentDoneMap = viewModel.doneMap.value
                setupAdapter(currentDoneMap, exercises)
            }
        }
    }

    private fun setupAdapter(doneMap: Map<String, Boolean>, exercisesList: List<Exercise>? = null) {
        val currentList = exercisesList ?: (adapter?.let {
            val dayCode = getDayCode(selectedDayMillis)
            allExercises.filter { it.dayCode.equals(dayCode, true) }
        } ?: emptyList())

        if (currentList.isEmpty()) return

        val dateKey = dateKey(selectedDayMillis)

        // Guardar la posición actual del scroll antes de actualizar el adapter
        val layoutManager = rvExercises.layoutManager as? LinearLayoutManager
        val scrollPosition = layoutManager?.findFirstVisibleItemPosition() ?: 0
        val scrollOffset = layoutManager?.findViewByPosition(scrollPosition)?.top ?: 0

        adapter = ExerciseChallengeAdapter(
            exercises = currentList,
            dateKey = dateKey,
            doneMap = doneMap,
            onCheckedChanged = { exercise, isChecked ->
                userId?.let { uid ->
                    viewModel.saveDoneStatus(uid, dateKey, exercise.id, isChecked)
                }
            }
        )
        rvExercises.adapter = adapter

        // Restaurar la posición del scroll después de actualizar el adapter
        layoutManager?.scrollToPositionWithOffset(scrollPosition, scrollOffset)
    }

    private fun getDayCode(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            Calendar.SUNDAY -> "SUN"
            else -> ""
        }
    }

    private fun updateSelectedDateLabel() {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())
        val dateStr = sdf.format(selectedDayMillis)
        tvSelectedDate.text = dateStr.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    private fun dateKey(millis: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(millis)

    private fun updateProgressUI(progressData: ProgressData) {
        // Actualizar la barra de progreso y el estado de completado del día
        progressBar.progress = progressData.progressPercentage
        tvProgressLabel.text = getString(
            R.string.calendar_progress_format,
            progressData.completedExercises,
            progressData.totalExercises
        )

        if (progressData.isCompleted && progressData.totalExercises > 0) {
            ivDayCompleted.visibility = View.VISIBLE
        } else {
            ivDayCompleted.visibility = View.GONE
        }
    }
}