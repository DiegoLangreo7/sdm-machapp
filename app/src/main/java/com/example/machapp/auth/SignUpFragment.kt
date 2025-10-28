package com.example.machapp.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentSignUpBinding
import com.example.machapp.util.ValidationUtils


class SignUpFragment : Fragment() {

    private var _binding: FragmentSignUpBinding? = null
    private val binding get() = _binding!!

    // Inyectar el ViewModel
    private val viewModel: AuthViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        AuthViewModelFactory(app.database.userDao(), app.sessionManager)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSignUpBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar el resultado del registro
        viewModel.authResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                AuthResult.SUCCESS -> {
                    Toast.makeText(context, "Usuario registrado", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(R.id.action_signUpFragment_to_mainMenuFragment)
                }
                AuthResult.FAIL_EMAIL_EXISTS -> {
                    Toast.makeText(context, "El email ya está en uso.", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    Toast.makeText(context, "Error de registro.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.signUpButton.setOnClickListener {
            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()
            val username = binding.usernameEditText.text.toString().trim()

            if (email.isEmpty() || password.isEmpty() || username.isEmpty()) {
                Toast.makeText(context, "Por favor, rellena todos los campos.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!ValidationUtils.isValidEmail(email)) {
                Toast.makeText(context, "El formato del email no es válido.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val passwordErrors = ValidationUtils.getPasswordErrors(password)
            if (passwordErrors.isNotEmpty()) {
                // Muestra el primer error de la lista
                Toast.makeText(context, passwordErrors.first(), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // --- Lógica de REGISTRO REAL ---
            // Usamos 'username' para 'fullName' y 'username' ya que el layout solo tiene un campo
            viewModel.signup(fullName = username, username = username, email = email, pass = password)
        }

        binding.signInPrompt.setOnClickListener {
            findNavController().navigate(R.id.action_signUpFragment_to_logInFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}