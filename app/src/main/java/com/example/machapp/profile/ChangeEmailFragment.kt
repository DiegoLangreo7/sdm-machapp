package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentChangeEmailBinding
import com.example.machapp.util.ValidationUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ChangeEmailFragment : Fragment() {

    private var _binding: FragmentChangeEmailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by activityViewModels {
        val app = (requireActivity().application as MachApp)
        ProfileViewModelFactory(app.sessionManager, app.applicationContext)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChangeEmailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar estado de carga usando Flow
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                binding.saveNewEmailButton.isEnabled = !isLoading
                binding.saveNewEmailButton.text = if (isLoading) {
                    getString(R.string.change_email_processing)
                } else {
                    getString(R.string.change_email_button_save)
                }

                // Bloqueamos los inputs también
                binding.newEmailInputLayout.isEnabled = !isLoading
                binding.passwordConfirmInputLayout.isEnabled = !isLoading
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.updateResult.collect { result ->
                when (result) {
                    UpdateResult.SUCCESS_EMAIL_VERIFICATION_SENT -> {
                        showVerificationSentDialog()
                    }
                    UpdateResult.FAIL_WRONG_PASSWORD -> {
                        binding.passwordConfirmInputLayout.error = getString(R.string.change_email_wrong_password)
                    }
                    UpdateResult.FAIL_EMAIL_TAKEN -> {
                        binding.newEmailInputLayout.error = getString(R.string.change_email_already_taken)
                    }
                    UpdateResult.FAIL_RECENT_LOGIN_REQUIRED -> {
                        binding.passwordConfirmInputLayout.error = getString(R.string.change_email_recent_login_required)
                    }
                    UpdateResult.FAIL_UNKNOWN -> {
                        binding.newEmailInputLayout.error = getString(R.string.change_email_error_unknown)
                    }
                    else -> { }
                }
            }
        }

        binding.saveNewEmailButton.setOnClickListener {
            // Limpiar errores previos
            clearErrors()

            val newEmail = binding.newEmailEditText.text.toString().trim()
            val password = binding.passwordConfirmEditText.text.toString().trim()

            if (!validateFields(newEmail, password)) {
                return@setOnClickListener
            }

            viewModel.updateEmail(newEmail, password)
        }
    }

    private fun clearErrors() {
        binding.newEmailInputLayout.error = null
        binding.passwordConfirmInputLayout.error = null
    }

    private fun validateFields(newEmail: String, password: String): Boolean {
        var isValid = true

        // Validar email vacío
        if (newEmail.isEmpty()) {
            binding.newEmailInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        } else if (!ValidationUtils.isValidEmail(newEmail)) {
            // Validar formato de email
            binding.newEmailInputLayout.error = getString(R.string.change_email_invalid_format)
            isValid = false
        }

        // Validar contraseña vacía
        if (password.isEmpty()) {
            binding.passwordConfirmInputLayout.error = getString(R.string.add_workout_error_required)
            isValid = false
        }

        return isValid
    }

    private fun showVerificationSentDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.change_email_verification_title)
            .setMessage(R.string.change_email_verification_message)
            .setPositiveButton(R.string.change_email_verification_ok) { dialog, _ ->
                dialog.dismiss()
                findNavController().popBackStack()
            }
            .setCancelable(false)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}