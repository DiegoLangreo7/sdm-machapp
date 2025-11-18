package com.example.machapp // Asegúrate de que sea tu paquete

import android.graphics.LinearGradient
import android.graphics.Shader
import android.widget.TextView
import androidx.core.content.ContextCompat

/**
 * Aplica un gradiente de color horizontal al texto de un TextView.
 */
fun TextView.setGradientText(colorStartId: Int, colorEndId: Int) {
    // Usamos 'post' para asegurarnos de que el TextView ya se ha "dibujado"
    // y sabemos cuánto mide el texto.
    this.post {
        val context = this.context
        val colorStart = ContextCompat.getColor(context, colorStartId)
        val colorEnd = ContextCompat.getColor(context, colorEndId)

        // Calculamos el ancho del texto para que el gradiente cubra to do
        val width = this.paint.measureText(this.text.toString())

        // Si el texto está vacío, no hacemos nada
        if (width == 0f) return@post

        // Creamos el shader (la "pintura" con gradiente)
        val textShader = LinearGradient(
            0f, 0f, width, 0f, // Coordenadas (de izquierda a derecha)
            intArrayOf(colorStart, colorEnd),
            null,
            Shader.TileMode.CLAMP
        )

        // Aplicamos el shader al pincel del TextView
        this.paint.shader = textShader

        // Forzamos al TextView a redibujarse
        this.invalidate()
    }
}