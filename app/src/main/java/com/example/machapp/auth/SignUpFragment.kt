package com.example.machapp.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentSignUpBinding
import com.example.machapp.util.ValidationUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch


class SignUpFragment : Fragment() {

    private var _binding: FragmentSignUpBinding? = null
    private val binding get() = _binding!!

    // Inyectar el ViewModel
    private val viewModel: AuthViewModel by viewModels {
        val app = (requireActivity().application as MachApp)
        AuthViewModelFactory(app.sessionManager)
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

        // Observar el resultado del registro usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.authResult.collect { result ->
                when (result) {
                    AuthResult.SUCCESS_VERIFICATION_SENT -> {
                        showVerificationSentDialog()
                    }
                    AuthResult.FAIL_EMAIL_EXISTS -> {
                        binding.emailInputLayout.error = getString(R.string.signup_email_exists)
                    }
                    AuthResult.FAIL_UNKNOWN -> {
                        binding.emailInputLayout.error = getString(R.string.signup_error_unknown)
                    }
                    else -> { }
                }
            }
        }

        binding.signUpButton.setOnClickListener {
            clearErrors()

            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()
            val username = binding.usernameEditText.text.toString().trim()

            if (!validateFields(email, password, username)) {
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

    private fun clearErrors() {
        binding.usernameInputLayout.error = null
        binding.emailInputLayout.error = null
        binding.passwordInputLayout.error = null
    }

    private fun validateFields(email: String, password: String, username: String): Boolean {
        var isValid = true

        if (username.isEmpty()) {
            binding.usernameInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        if (email.isEmpty()) {
            binding.emailInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        } else if (!ValidationUtils.isValidEmail(email)) {
            binding.emailInputLayout.error = getString(R.string.change_email_invalid_format)
            isValid = false
        }

        if (password.isEmpty()) {
            binding.passwordInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        } else {
            val passwordErrors = ValidationUtils.getPasswordErrors(password)
            if (passwordErrors.isNotEmpty()) {
                binding.passwordInputLayout.error = passwordErrors.first()
                isValid = false
            }
        }

        return isValid
    }

    private fun showVerificationSentDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.signup_verification_title)
            .setMessage(R.string.signup_verification_message)
            .setPositiveButton(R.string.signup_verification_ok) { dialog, _ ->
                dialog.dismiss()
                findNavController().navigate(R.id.action_signUpFragment_to_logInFragment)
            }
            .setCancelable(false)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}