package com.example.machapp.calendar

import android.os.Bundle
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.ExerciseAdapter
import com.example.machapp.workout.WorkOut
import java.util.Calendar

class CalendarFragment : Fragment() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvHeader: TextView
    private lateinit var rvDayExercises: RecyclerView
    private lateinit var exerciseAdapter: ExerciseAdapter

    private var allExercises: List<Exercise> = emptyList()
    private var activeRoutine: WorkOut? = null

    private val viewModel: CalendarViewModel by viewModels {
        val app = requireActivity().application as MachApp
        CalendarViewModelFactory(app.database)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_calendar, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        calendarView = view.findViewById(R.id.calendarView)
        tvHeader = view.findViewById(R.id.tvHeader)
        rvDayExercises = view.findViewById(R.id.rvDayExercises)

        exerciseAdapter = ExerciseAdapter()
        rvDayExercises.layoutManager = LinearLayoutManager(requireContext())
        rvDayExercises.adapter = exerciseAdapter

        tvHeader.isClickable = true
        tvHeader.setOnClickListener { onHeaderClick() }

        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId <= 0L) {
            tvHeader.text = getString(R.string.calendar_login_prompt)
            // Permite navegar a rutinas para que el usuario pueda autenticarse y verlas
            return
        }

        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            allExercises = list
            showExercisesForMillis(calendarView.date)
        }

        viewModel.activeRoutine.observe(viewLifecycleOwner) { routine ->
            activeRoutine = routine
            updateHeader()
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                tvHeader.text = msg
                exerciseAdapter.submit(emptyList())
            }
        }

        viewModel.loadForUser(userId)

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            showExercisesForMillis(cal.timeInMillis)
        }
    }

    private fun onHeaderClick() {
        val navController = findNavController()
        val routine = activeRoutine
        if (routine != null) {
            // Navega a detalles de la rutina activa
            val bundle = Bundle().apply {
                putParcelable("arg_workout", routine as Parcelable)
            }
            navController.navigate(R.id.workOutDetailsFragment, bundle)
        } else {
            // No hay rutina activa: navega a la lista de rutinas
            navController.navigate(R.id.workOutFragment)
        }
    }

    private fun showExercisesForMillis(millis: Long) {
        if (allExercises.isEmpty()) {
            exerciseAdapter.submit(emptyList())
            updateHeader()
            return
        }

        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val dayName = dayNameFromCalendar(dayOfWeek)

        val exercisesForDay = allExercises.filter {
            it.day.trim().equals(dayName, ignoreCase = true)
        }

        updateHeader()
        exerciseAdapter.submit(exercisesForDay)
    }

    private fun updateHeader() {
        tvHeader.text = activeRoutine?.let {
            getString(R.string.calendar_header_active, it.workOutName)
        } ?: getString(R.string.calendar_header_inactive)
    }

    private fun dayNameFromCalendar(dayOfWeek: Int): String =
        when (dayOfWeek) {
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miercoles"
            Calendar.THURSDAY -> "Jueves"
            Calendar.FRIDAY -> "Viernes"
            Calendar.SATURDAY -> "Sabado"
            Calendar.SUNDAY -> "Domingo"
            else -> ""
        }
}
