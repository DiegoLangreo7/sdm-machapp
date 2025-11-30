package com.example.machapp.profile

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import coil.load
import com.example.machapp.MachApp
import com.example.machapp.R
import com.example.machapp.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    // Usamos activityViewModels para compartirlo con los fragmentos de edición
    private val viewModel: ProfileViewModel by activityViewModels {
        val app = (requireActivity().application as MachApp)
        ProfileViewModelFactory(app.sessionManager)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observar la imagen de perfil
        viewModel.profileImageUri.observe(viewLifecycleOwner) { uriString ->
            if (uriString != null) {
                binding.profileImage.load(Uri.parse(uriString)) {
                    placeholder(R.drawable.baseline_account_circle_24)
                    error(R.drawable.baseline_account_circle_24)
                }
            } else {
                binding.profileImage.setImageResource(R.drawable.baseline_account_circle_24)
            }
        }

        // Observar los datos del usuario
        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                binding.userName.text = user.fullName
                binding.userNickname.text = "@${user.username}"
                // Aquí también podrías cargar la imagen de perfil si tuvieras el campo en la BD
            } else {
                // Si el usuario es nulo (sesión corrupta o logout), volvemos al login
                // Verificar que estamos en un estado válido para navegar
                if (isAdded) {
                    try {
                        findNavController().navigate(R.id.action_profileFragment_to_logInFragment)
                    } catch (e: Exception) {
                        // Navegación ya en curso o destino inválido
                    }
                }
            }
        }

        // Cargar los datos del usuario al crear la vista
        viewModel.loadCurrentUser()

        binding.logoutButton.setOnClickListener {
            viewModel.logout() // Limpia la sesión
        }

        binding.editProfileCard.setOnClickListener {
            Log.d("ProfileFragment", "Botón Editar Perfil CLICADO")
            findNavController().navigate(R.id.action_profileFragment_to_editProfileFragment)
        }
        binding.changeEmailCard.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_changeEmailFragment)
        }
        binding.changePasswordCard.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_changePasswordFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}