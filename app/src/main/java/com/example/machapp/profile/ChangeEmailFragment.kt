package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentChangeEmailBinding
import com.example.machapp.util.ValidationUtils

class ChangeEmailFragment : Fragment() {

    private var _binding: FragmentChangeEmailBinding? = null
    private val binding get() = _binding!!

    // Compartir ViewModel
    private val viewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentChangeEmailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar el resultado
        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                UpdateResult.SUCCESS -> {
                    Toast.makeText(context, "Email actualizado", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                    findNavController().popBackStack()
                }
                UpdateResult.FAIL_WRONG_PASSWORD -> {
                    Toast.makeText(context, "La contraseña es incorrecta", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_EMAIL_TAKEN -> {
                    Toast.makeText(context, "Ese email ya está en uso", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                UpdateResult.FAIL_UNKNOWN -> {
                    Toast.makeText(context, "Error al actualizar", Toast.LENGTH_SHORT).show()
                    viewModel.clearUpdateResult()
                }
                else -> { /* No hacer nada si es null */ }
            }
        }

        binding.saveNewEmailButton.setOnClickListener {
            val newEmail = binding.newEmailEditText.text.toString().trim()
            val password = binding.passwordConfirmEditText.text.toString().trim()

            if (newEmail.isEmpty() || password.isEmpty()) {
                Toast.makeText(context, "Rellena todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!ValidationUtils.isValidEmail(newEmail)) {
                Toast.makeText(context, "El formato del email no es válido.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.updateEmail(newEmail, password)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        // Reseteamos el LiveData si el usuario sale sin guardar
        viewModel.clearUpdateResult()
    }
}