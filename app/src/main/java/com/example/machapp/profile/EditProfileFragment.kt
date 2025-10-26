package com.example.machapp.profile

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentEditProfileBinding

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    // Compartir ViewModel con ProfileFragment
    private val viewModel: ProfileViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar al usuario para rellenar los campos
        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                binding.nameEditText.setText(user.fullName)
                binding.nicknameEditText.setText(user.username)
            }
        }

        // Observar el resultado de la actualización
        viewModel.updateResult.observe(viewLifecycleOwner) { result ->
            if (result == UpdateResult.SUCCESS) {
                Toast.makeText(context, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                viewModel.clearUpdateResult() // Limpiar el evento
                findNavController().popBackStack() // Volver atrás
            } else if (result != null) {
                Toast.makeText(context, "Error al actualizar", Toast.LENGTH_SHORT).show()
                viewModel.clearUpdateResult()
            }
        }

        binding.saveChangesButton.setOnClickListener {
            val fullName = binding.nameEditText.text.toString().trim()
            val username = binding.nicknameEditText.text.toString().trim()

            if (fullName.isEmpty() || username.isEmpty()) {
                Toast.makeText(context, "Los campos no pueden estar vacíos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.updateUserProfile(fullName, username)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}