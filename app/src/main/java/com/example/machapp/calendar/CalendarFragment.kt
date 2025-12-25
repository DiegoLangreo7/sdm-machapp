package com.example.machapp.calendar

import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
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

class CalendarFragment : Fragment() {

    private lateinit var tvHeader: TextView
    private lateinit var tvSelectedDate: TextView
    private lateinit var btnPrevDay: ImageButton
    private lateinit var btnNextDay: ImageButton
    private lateinit var rvDayExercises: RecyclerView

    // Nuevo adapter tipo "desafío"
    private lateinit var challengeAdapter: ExerciseChallengeAdapter

    private var allExercises: List<Exercise> = emptyList()
    private var activeRoutine: WorkOut? = null

    /**
     * Día seleccionado (en millis) para mostrar la fecha y filtrar ejercicios por día de semana.
     * Se inicializa a "hoy".
     */
    private var selectedDayMillis: Long = System.currentTimeMillis()

    /**
     * Estado "realizado" en memoria.
     * Clave = yyyyMMdd + ":" + exerciseId (así es por día + ejercicio).
     */
    private val doneMap: MutableMap<String, Boolean> = mutableMapOf()

    private val viewModel: CalendarViewModel by viewModels {
        CalendarViewModelFactory()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_calendar, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvHeader = view.findViewById(R.id.tvHeader)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        btnPrevDay = view.findViewById(R.id.btnPrevDay)
        btnNextDay = view.findViewById(R.id.btnNextDay)
        rvDayExercises = view.findViewById(R.id.rvDayExercises)

        // Adapter "desafío": foto + título + checkbox
        challengeAdapter = ExerciseChallengeAdapter(
            isDone = { ex -> doneMap[doneKeyFor(ex, selectedDayMillis)] == true },
            onDoneChanged = { ex, done ->
                doneMap[doneKeyFor(ex, selectedDayMillis)] = done
                // Si queréis persistir (Firestore/Room/DataStore), este es el punto.
            }
        )

        rvDayExercises.layoutManager = LinearLayoutManager(requireContext())
        rvDayExercises.adapter = challengeAdapter

        tvHeader.setOnClickListener { onHeaderClick() }

        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId.isNullOrEmpty()) {
            tvHeader.text = getString(R.string.calendar_login_prompt)
            challengeAdapter.submitList(emptyList())
            return
        }

        // Estado inicial: hoy
        updateSelectedDateLabel()
        showExercisesForMillis(selectedDayMillis)

        btnPrevDay.setOnClickListener {
            selectedDayMillis = Calendar.getInstance().apply {
                timeInMillis = selectedDayMillis
                add(Calendar.DAY_OF_YEAR, -1)
            }.timeInMillis

            updateSelectedDateLabel()
            showExercisesForMillis(selectedDayMillis)
        }

        btnNextDay.setOnClickListener {
            selectedDayMillis = Calendar.getInstance().apply {
                timeInMillis = selectedDayMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis

            updateSelectedDateLabel()
            showExercisesForMillis(selectedDayMillis)
        }

        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            allExercises = list
            showExercisesForMillis(selectedDayMillis)
        }

        viewModel.activeRoutine.observe(viewLifecycleOwner) { routine ->
            activeRoutine = routine
            updateHeader()
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                tvHeader.text = msg
                challengeAdapter.submitList(emptyList())
            }
        }

        viewModel.loadForUser(userId)
    }

    private fun onHeaderClick() {
        val nav = findNavController()
        activeRoutine?.let {
            nav.navigate(
                R.id.workOutDetailsFragment,
                Bundle().apply { putParcelable("arg_workout", it as Parcelable) }
            )
        } ?: nav.navigate(R.id.workOutFragment)
    }

    private fun updateSelectedDateLabel() {
        // Incluye día de semana, localizado (ES/EN según el sistema)
        val dateFormatForCalendar = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault())
        tvSelectedDate.text = dateFormatForCalendar.format(selectedDayMillis)
    }

    private fun showExercisesForMillis(millis: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayCode = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            Calendar.SUNDAY -> "SUN"
            else -> ""
        }

        val exercisesForDay = allExercises.filter { it.dayCode.equals(dayCode, true) }
        updateHeader()
        challengeAdapter.submitList(exercisesForDay)
    }

    private fun updateHeader() {
        tvHeader.text = activeRoutine?.workOutName ?: getString(R.string.calendar_header_inactive)
    }

    private fun doneKeyFor(exercise: Exercise, dayMillis: Long): String {
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(dayMillis)
        return "$dayKey:${exercise.id}"
    }
}
