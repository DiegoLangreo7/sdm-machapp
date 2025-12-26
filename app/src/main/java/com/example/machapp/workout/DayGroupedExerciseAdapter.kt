package com.example.machapp.workout

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.machapp.R
import com.example.machapp.i18n.I18nMaps

class DayGroupedExerciseAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val data = mutableListOf<DayExerciseItem>()

    fun submit(list: List<DayExerciseItem>) {
        data.clear(); data.addAll(list); notifyDataSetChanged()
    }

    /**
     * Asegura que dentro de cada grupo (Header + sus ExerciseRow) las filas de Exercise
     * aparezcan con lo más nuevo a la izquierda. Esto se logra invirtiendo el orden
     * relativo de los elementos ExerciseRow por cada Header.
     */
    fun ensureNewestToLeft() {
        // Construimos una nueva lista reorganizada
        val result = mutableListOf<DayExerciseItem>()
        var i = 0
        while (i < data.size) {
            val item = data[i]
            if (item is DayExerciseItem.Header) {
                // Añadimos la cabecera
                result.add(item)
                i++
                // Recolectamos los exercise rows hasta la siguiente cabecera
                val buffer = mutableListOf<DayExerciseItem.ExerciseRow>()
                while (i < data.size && data[i] is DayExerciseItem.ExerciseRow) {
                    buffer.add(data[i] as DayExerciseItem.ExerciseRow)
                    i++
                }
                // Invertimos para que lo más nuevo quede primero (izquierda)
                buffer.reverse()
                result.addAll(buffer)
            } else {
                // Si por alguna razón hay filas sin cabecera, las añadimos tal cual
                result.add(item)
                i++
            }
        }
        data.clear()
        data.addAll(result)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = data.size

    override fun getItemViewType(position: Int): Int = when (data[position]) { is DayExerciseItem.Header -> 0; is DayExerciseItem.ExerciseRow -> 1 }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder = when (viewType) {
        0 -> HeaderVH(LayoutInflater.from(parent.context).inflate(R.layout.item_day_header, parent, false))
        else -> ExerciseVH(LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = data[position]) {
            is DayExerciseItem.Header -> (holder as HeaderVH).bind(item.day)
            is DayExerciseItem.ExerciseRow -> (holder as ExerciseVH).bind(item.exercise)
        }
    }

    private class HeaderVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvDay: TextView = view.findViewById(R.id.tvDayHeader)
        fun bind(dayCode: String) { tvDay.text = I18nMaps.dayLabel(itemView.context, dayCode) }
    }

    private class ExerciseVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTitle: TextView = view.findViewById(R.id.tvExerciseTitle)
        private val tvMeta: TextView = view.findViewById(R.id.tvExerciseMeta)
        private val imgExercise: ImageView = view.findViewById(R.id.imgExercise)
        fun bind(e: Exercise) {
            tvTitle.text = e.title

            // Mostrar información según el tipo de ejercicio
            if (e.exerciseType == "TIME") {
                tvMeta.text = "${e.durationMinutes} min"
            } else {
                val restWord = itemView.context.getString(R.string.exercise_keyword_rest)
                tvMeta.text = itemView.context.getString(
                    R.string.exercise_meta_format,
                    e.sets,
                    e.repsPerSet,
                    restWord,
                    e.restSeconds
                )
            }

            imgExercise.load(e.imagenUrl) {
                crossfade(true);
            }
        }
    }
}
