package com.example.machapp

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.navigation.NavOptions

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfig: AppBarConfiguration
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val bottomNavView = findViewById<BottomNavigationView>(R.id.mainNav)
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
        navController = navHostFragment.navController

        // Pantallas principales (sin flecha de retroceso)
        appBarConfig = AppBarConfiguration(
            setOf(
                R.id.logInFragment,
                R.id.signUpFragment,
                R.id.mainMenuFragment,
                R.id.workOutFragment,
                R.id.calendarFragment,
                R.id.progressFragment,
                R.id.profileFragment
            )
        )

        setupActionBarWithNavController(navController, appBarConfig)

        // --- SUSTITUIMOS setupWithNavController POR LA LÓGICA MANUAL ---

        bottomNavView.setOnItemSelectedListener { item ->
            // Construimos las opciones de navegación para un comportamiento correcto
            val builder = NavOptions.Builder()
                .setLaunchSingleTop(true) // No relanzar el fragment si ya está en la cima
                .setPopUpTo(navController.graph.startDestinationId, false) // Limpia la pila hasta el inicio

            val options = builder.build()

            try {
                // Navegamos al destino del ítem con las opciones definidas
                navController.navigate(item.itemId, null, options)
                true // Indicamos que hemos manejado la selección
            } catch (e: IllegalArgumentException) {
                // Esto puede ocurrir si el ID del menú no coincide con un destino
                false // Indicamos que no se manejó
            }
        }

        // Listener para la visibilidad y para actualizar el menú al navegar desde las tarjetas
        navController.addOnDestinationChangedListener { _, destination, _ ->
            // Gestionar visibilidad
            if (destination.id == R.id.mainMenuFragment) {
                bottomNavView.visibility = View.GONE
            }
            else if (destination.id == R.id.logInFragment) {
                bottomNavView.visibility = View.GONE
            }
            else if (destination.id == R.id.signUpFragment) {
                bottomNavView.visibility = View.GONE
            }
            else {
                bottomNavView.visibility = View.VISIBLE
            }

            // Sincronizar el estado del menú inferior
            // Esto asegura que si navegas desde una tarjeta, el menú se actualiza
            val menu = bottomNavView.menu
            for (i in 0 until menu.size()) {
                val item = menu.getItem(i)
                if (item.itemId == destination.id) {
                    item.isChecked = true
                    break
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfig) || super.onSupportNavigateUp()
    }
}