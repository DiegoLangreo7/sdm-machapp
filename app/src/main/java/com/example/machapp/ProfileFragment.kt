package com.example.machapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    // Referencia al View Binding para este fragmento
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla el layout usando View Binding
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.logoutButton.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_logInFragment)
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
        // Limpia la referencia al binding para evitar fugas de memoria
        _binding = null
    }
}