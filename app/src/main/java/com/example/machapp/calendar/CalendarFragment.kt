package com.example.machapp.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CalendarView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class CalendarFragment : Fragment() {

    private lateinit var calendarView: CalendarView
    private lateinit var tvDayExercises: TextView

    // Ejercicios de la rutina activa
    private var exercises: List<Exercise> = emptyList()
    private var activeRoutineName: String? = null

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
        tvDayExercises = view.findViewById(R.id.tvDayExercises)

        val app = requireActivity().application as MachApp
        val userId = app.sessionManager.getUserId()

        if (userId <= 0L) {
            tvDayExercises.text = "Inicia sesión para ver tu rutina en el calendario."
        } else {
            // Cargar rutina activa y ejercicios desde Room
            lifecycleScope.launch {
                val (exList, routineName, errorMsg) = withContext(Dispatchers.IO) {
                    val db = app.database
                    val userDao = db.userDao()
                    val workOutDao = db.workOutDao()
                    val exerciseDao = db.exerciseDao()

                    val user = userDao.findById(userId)
                        ?: return@withContext Triple(emptyList<Exercise>(), null, "Usuario no encontrado.")

                    val activeId = user.activeWorkOutId
                        ?: return@withContext Triple(emptyList<Exercise>(), null, "No tienes ninguna rutina seleccionada.")

                    val workout = workOutDao.findById(activeId)
                        ?: return@withContext Triple(emptyList<Exercise>(), null, "La rutina seleccionada ya no existe.")

                    val exs = exerciseDao.findExercisesByWorkOutId(activeId)
                    Triple(exs, workout.workOutName, null)
                }

                if (errorMsg != null) {
                    exercises = emptyList()
                    activeRoutineName = null
                    tvDayExercises.text = errorMsg
                } else {
                    exercises = exList
                    activeRoutineName = routineName
                    // Mostrar ejercicios para el día actualmente seleccionado (hoy)
                    showExercisesForMillis(calendarView.date)
                }
            }
        }

        // Cuando el usuario selecciona un día en el calendario
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            showExercisesForMillis(cal.timeInMillis)
        }
    }

    private fun showExercisesForMillis(millis: Long) {
        if (!this::tvDayExercises.isInitialized) return

        if (exercises.isEmpty()) {
            tvDayExercises.text = activeRoutineName?.let {
                "Rutina activa: $it\n\nNo hay ejercicios programados."
            } ?: "No hay rutina activa."
            return
        }

        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val dayName = dayNameFromCalendar(dayOfWeek)

        val exercisesForDay = exercises.filter { it.day.equals(dayName, ignoreCase = true) }

        val header = activeRoutineName?.let { "Rutina activa: $it\n\n" } ?: ""

        tvDayExercises.text = if (exercisesForDay.isEmpty()) {
            header + "No hay ejercicios para $dayName."
        } else {
            buildString {
                append(header)
                append("Ejercicios para $dayName:\n\n")
                exercisesForDay.forEach { ex ->
                    append("• ${ex.title}\n")
                }
            }
        }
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
