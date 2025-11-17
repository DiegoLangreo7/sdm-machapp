package com.example.machapp.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.ExerciseAdapter
import java.util.Calendar

class CalendarFragment : Fragment() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvHeader: TextView
    private lateinit var rvDayExercises: RecyclerView
    private lateinit var exerciseAdapter: ExerciseAdapter

    // Lista completa de ejercicios de la rutina activa
    private var allExercises: List<Exercise> = emptyList()
    private var activeRoutineName: String? = null

    private val viewModel: CalendarViewModel by viewModels {
        val app = requireActivity().application as MachApp
        CalendarViewModelFactory(app.database)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        calendarView = view.findViewById(R.id.calendarView)
        tvHeader = view.findViewById(R.id.tvHeader)
        rvDayExercises = view.findViewById(R.id.rvDayExercises)

        // RecyclerView con los mismos item_exercise que usas en detalles de rutina
        exerciseAdapter = ExerciseAdapter()
        rvDayExercises.layoutManager = LinearLayoutManager(requireContext())
        rvDayExercises.adapter = exerciseAdapter

        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId <= 0L) {
            tvHeader.text = "Inicia sesión para ver tu rutina en el calendario."
            return
        }

        // Observar estado del ViewModel
        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            allExercises = list
            // Al cambiar la lista, recalculamos el día seleccionado
            showExercisesForMillis(calendarView.date)
        }

        viewModel.activeRoutineName.observe(viewLifecycleOwner) { name ->
            activeRoutineName = name
            updateHeader(null) // se recalcula sólo la cabecera
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                tvHeader.text = msg
                // Si hay error, vaciamos la lista
                exerciseAdapter.submit(emptyList())
            }
        }

        // Carga rutina activa del usuario
        viewModel.loadForUser(userId)

        // Cuando el usuario cambia de día en el calendario
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            showExercisesForMillis(cal.timeInMillis)
        }
    }

    private fun showExercisesForMillis(millis: Long) {
        if (allExercises.isEmpty()) {
            // No hay ejercicios cargados (o hay error)
            exerciseAdapter.submit(emptyList())
            updateHeader(null)
            return
        }

        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val dayName = dayNameFromCalendar(dayOfWeek)

        val exercisesForDay = allExercises.filter {
            it.day.trim().equals(dayName, ignoreCase = true)
        }

        // Actualiza cabecera con nombre de rutina y día
        updateHeader(dayName)

        // Pasa SOLO los ejercicios del día al adapter (se verán como item_exercise)
        exerciseAdapter.submit(exercisesForDay)
    }

    private fun updateHeader(dayName: String?) {
        val routinePart = activeRoutineName?.let { "Rutina activa: $it" } ?: "Sin rutina activa"

        val dayPart = dayName?.let { " • $it" } ?: ""

        tvHeader.text = routinePart + dayPart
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
