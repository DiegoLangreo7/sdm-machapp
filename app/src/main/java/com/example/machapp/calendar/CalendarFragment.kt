package com.example.machapp.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.workout.Exercise
import com.example.machapp.workout.WorkOut
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class CalendarFragment : Fragment() {

    private lateinit var tvHeader: TextView
    private lateinit var tvSelectedDate: TextView
    private lateinit var svExercises: ScrollView
    private lateinit var llExercisesContainer: LinearLayout

    private var selectedDayMillis: Long = System.currentTimeMillis()
    private var currentExercises: List<Exercise> = emptyList()
    private var userId: String? = null
    private var activeWorkout: WorkOut? = null

    private var downX = 0f
    private var downY = 0f
    private val swipeThresholdPx = 120

    private val viewModel: CalendarViewModel by viewModels()

    private val doneChangeListener = CompoundButton.OnCheckedChangeListener { button, checked ->
        val tag = button.tag as? Pair<String, Exercise> ?: return@OnCheckedChangeListener
        val ex = tag.second
        val dk = dateKey(selectedDayMillis)

        userId?.let { uid ->
            viewModel.saveDoneStatus(uid, dk, ex, checked)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_calendar, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvHeader = view.findViewById(R.id.tvHeader)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        svExercises = view.findViewById(R.id.svExercises)
        llExercisesContainer = view.findViewById(R.id.llExercisesContainer)

        val app = requireActivity().application as MachApp
        userId = app.sessionManager.getUserId()

        updateSelectedDateLabel()

        svExercises.setOnTouchListener { _, event ->
            handleSwipe(event)
            false
        }

        userId?.let { viewModel.loadForUser(it) }

        viewModel.activeWorkoutName.observe(viewLifecycleOwner) { name ->
            tvHeader.text = name ?: getString(R.string.calendar_header_inactive)
        }

        // 🔹 NUEVO: observar WorkOut completo
        viewModel.activeWorkout.observe(viewLifecycleOwner) {
            activeWorkout = it
        }

        // 🔹 NAVEGACIÓN DIRECTA CORRECTA
        tvHeader.setOnClickListener {
            val workout = activeWorkout ?: return@setOnClickListener

            val args = Bundle().apply {
                putParcelable("arg_workout", workout)
            }

            findNavController().navigate(
                R.id.workOutDetailsFragment,
                args
            )
        }

        viewModel.exercises.observe(viewLifecycleOwner) { list ->
            currentExercises = list ?: emptyList()
            showExercisesForSelectedDay()
        }

        viewModel.doneMap.observe(viewLifecycleOwner) {
            updateRenderedCheckboxes()
        }
    }

    private fun handleSwipe(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val diffX = event.x - downX
                val diffY = event.y - downY
                if (abs(diffX) > abs(diffY) && abs(diffX) > swipeThresholdPx) {
                    if (diffX < 0) goToNextDay() else goToPreviousDay()
                }
            }
        }
    }

    private fun goToPreviousDay() {
        selectedDayMillis = Calendar.getInstance().apply {
            timeInMillis = selectedDayMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        updateSelectedDateLabel()
        showExercisesForSelectedDay()
    }

    private fun goToNextDay() {
        selectedDayMillis = Calendar.getInstance().apply {
            timeInMillis = selectedDayMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        updateSelectedDateLabel()
        showExercisesForSelectedDay()
    }

    private fun showExercisesForSelectedDay() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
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

        val exercisesForDay = currentExercises.filter {
            it.dayCode.equals(dayCode, true)
        }

        val dk = dateKey(selectedDayMillis)
        userId?.let { viewModel.loadDoneStatus(it, dk, exercisesForDay) }

        renderExercises(exercisesForDay, dk)
    }

    private fun renderExercises(exercises: List<Exercise>, dateKey: String) {
        llExercisesContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        exercises.forEach { ex ->
            val item = inflater.inflate(R.layout.item_exercise_calendar, llExercisesContainer, false)

            val tvName = item.findViewById<TextView>(R.id.tvExerciseName)
            val tvDesc = item.findViewById<TextView>(R.id.tvExerciseDescription)
            val ivPhoto = item.findViewById<ImageView>(R.id.ivExercisePhoto)
            val cbDone = item.findViewById<CheckBox>(R.id.cbDone)

            tvName.text = ex.title
            tvDesc.text = buildExerciseDescription(ex)

            ivPhoto.load(ex.imagenUrl)

            val key = "${dateKey}_${ex.id}"
            cbDone.tag = Pair(key, ex)

            cbDone.setOnCheckedChangeListener(null)
            cbDone.isChecked = viewModel.doneMap.value?.get(key) == true
            cbDone.setOnCheckedChangeListener(doneChangeListener)

            item.setOnClickListener {
                cbDone.isChecked = !cbDone.isChecked
            }

            llExercisesContainer.addView(item)
        }
    }

    private fun updateRenderedCheckboxes() {
        val map = viewModel.doneMap.value ?: return
        for (i in 0 until llExercisesContainer.childCount) {
            val item = llExercisesContainer.getChildAt(i)
            val cb = item.findViewById<CheckBox>(R.id.cbDone) ?: continue
            val tag = cb.tag as? Pair<String, Exercise> ?: continue
            cb.setOnCheckedChangeListener(null)
            cb.isChecked = map[tag.first] == true
            cb.setOnCheckedChangeListener(doneChangeListener)
        }
    }

    private fun buildExerciseDescription(ex: Exercise): String {
        val seriesPart = "${ex.sets}x${ex.repsPerSet}"
        val restPart = if (ex.restSeconds > 0) " · descanso ${ex.restSeconds} s" else ""
        return seriesPart + restPart
    }

    private fun updateSelectedDateLabel() {
        val sdf = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault())
        tvSelectedDate.text = sdf.format(selectedDayMillis)
    }

    private fun dateKey(millis: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(millis)
}
