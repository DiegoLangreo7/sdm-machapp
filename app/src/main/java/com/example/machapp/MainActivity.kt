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
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.navigation.NavOptions
import androidx.core.view.get
import androidx.core.view.size

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfig: AppBarConfiguration
    private lateinit var navController: NavController
    private lateinit var toolbar: MaterialToolbar
    private lateinit var appBarLayout: AppBarLayout

    // Títulos personalizados por destino
    private val customTitles: Map<Int, Int> = mapOf(
        R.id.workOutFragment to R.string.activity_title_workouts,
        R.id.profileFragment to R.string.activity_title_profile,
        R.id.progressFragment to R.string.activity_title_progress,
        R.id.calendarFragment to R.string.activity_title_calendar,
        R.id.workOutDetailsFragment to R.string.activity_title_workout_details,
        R.id.editProfileFragment to R.string.edit_profile_title,
        R.id.changePasswordFragment to R.string.change_password_title,
        R.id.changeEmailFragment to R.string.change_email_title,
        R.id.changeNotificationFragment to R.string.notification_settings,
        R.id.addWorkOutFragment to R.string.add_workout_title_add,
        R.id.communityWorkoutsFragment to R.string.community_routines_title
    )

    // Destinos donde no debe verse la barra superior
    private val hideActionBarDestinations = setOf(
        R.id.mainMenuFragment,
        R.id.logInFragment,
        R.id.signUpFragment
    )
    private val requestNotificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        // Configurar el Toolbar personalizado
        toolbar = findViewById(R.id.toolbar)
        appBarLayout = findViewById(R.id.appBarLayout)
        setSupportActionBar(toolbar)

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

        toolbar.setupWithNavController(navController, appBarConfig)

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
            for (i in 0 until menu.size) {
                val it = menu[i]
                if (it.itemId == destination.id) {
                    it.isChecked = true
                    break
                }
            }

            // Mostrar/ocultar AppBar según destino y título
            applyActionBarVisibility(destination.id)
            //Pedir permiso de las notificaciones
            askNotificationPermissionIfNeeded()
        }
    }

    private fun applyActionBarVisibility(destinationId: Int?) {
        if (destinationId == null) return

        val customResId = customTitles[destinationId]
        val shouldHide = hideActionBarDestinations.contains(destinationId) || customResId == null

        if (shouldHide) {
            appBarLayout.visibility = View.GONE
        } else {
            appBarLayout.visibility = View.VISIBLE
            toolbar.title = customResId?.let { getString(it) }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfig) || super.onSupportNavigateUp()
    }
    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) == PackageManager.PERMISSION_GRANTED -> {
                }
                else -> {
                    requestNotificationPermissionLauncher.launch(permission)
                }
            }
        }
    }

}
