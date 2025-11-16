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

    // Títulos personalizados por destino
    private val customTitles: Map<Int, String> = mapOf(
        R.id.workOutFragment to "Entrenamientos",
        R.id.profileFragment to "Mi perfil",
        R.id.progressFragment to "Progreso",
        R.id.calendarFragment to "Calendario",
        R.id.workOutDetailsFragment to "Detalles del entrenamiento",
        R.id.editProfileFragment to "Editar perfil",
        R.id.changePasswordFragment to "Cambiar contraseña",
        R.id.changeEmailFragment to "Cambiar email",
        R.id.addWorkOutFragment to "Añadir rutina"
    )

    // Destinos donde no debe verse la barra superior
    private val hideActionBarDestinations = setOf(
        R.id.mainMenuFragment,
        R.id.logInFragment,
        R.id.signUpFragment
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val bottomNavView = findViewById<BottomNavigationView>(R.id.mainNav)
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragmentContainerView) as NavHostFragment
        navController = navHostFragment.navController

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

        // Estado inicial
        applyActionBarVisibility(navController.currentDestination?.id)

        bottomNavView.setOnItemSelectedListener { item ->
            val options = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(navController.graph.startDestinationId, false)
                .build()
            try {
                navController.navigate(item.itemId, null, options)
                true
            } catch (_: IllegalArgumentException) {
                false
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            // Visibilidad del BottomNavigation
            bottomNavView.visibility = when (destination.id) {
                R.id.mainMenuFragment, R.id.logInFragment, R.id.signUpFragment -> View.GONE
                else -> View.VISIBLE
            }

            // Sincronizar item seleccionado
            val menu = bottomNavView.menu
            for (i in 0 until menu.size()) {
                val it = menu.getItem(i)
                if (it.itemId == destination.id) {
                    it.isChecked = true
                    break
                }
            }

            // Mostrar/ocultar ActionBar según destino y título
            applyActionBarVisibility(destination.id)
        }
    }

    private fun applyActionBarVisibility(destinationId: Int?) {
        if (destinationId == null) return
        val custom = customTitles[destinationId]

        val shouldHide = hideActionBarDestinations.contains(destinationId) || custom.isNullOrEmpty()
        if (shouldHide) {
            supportActionBar?.hide()
            // Evitar sombras si la barra se oculta
            supportActionBar?.elevation = 0f
        } else {
            supportActionBar?.show()
            supportActionBar?.setDisplayShowTitleEnabled(true)
            supportActionBar?.title = custom
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfig) || super.onSupportNavigateUp()
    }
}
