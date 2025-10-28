package com.example.machapp.profile

import java.io.File
import java.io.FileOutputStream
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.machapp.databinding.FragmentEditProfileBinding
import androidx.activity.result.contract.ActivityResultContracts
import coil.load
import com.example.machapp.R

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    // Compartir ViewModel con ProfileFragment
    private val viewModel: ProfileViewModel by activityViewModels()

    /**
     * Launcher para el selector de imágenes.
     * Copia la imagen seleccionada al almacenamiento interno de la app
     * y guarda la ruta a esa copia.
     */
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { sourceUri: Uri? ->
        sourceUri?.let {
            try {
                // 1. Obtener el ID de usuario para un nombre de archivo único
                val userId = viewModel.currentUser.value?.id
                if (userId == null || userId == 0L) {
                    Toast.makeText(context, "Error: Sesión no válida", Toast.LENGTH_SHORT).show()
                    return@let
                }
                val fileName = "profile_${userId}.jpg"

                // 2. Definir el archivo de destino en el almacenamiento interno privado
                val destinationFile = File(requireContext().filesDir, fileName)

                // 3. Abrir streams para leer la imagen de la galería y escribirla en el archivo interno
                val inputStream = requireActivity().contentResolver.openInputStream(sourceUri)
                val outputStream = FileOutputStream(destinationFile)

                // 4. Copiar el archivo
                inputStream?.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }

                // 5. Obtener el URI del *nuevo archivo interno*
                // Coil necesita que borremos la caché si la imagen se sobrescribe
                val newFileUri = Uri.fromFile(destinationFile)

                // 6. Actualizar la UI
                binding.profileImageEdit.load(newFileUri) {
                    placeholder(R.drawable.baseline_account_circle_24)
                    error(R.drawable.baseline_account_circle_24)
                    // Importante: Evita que Coil use una versión en caché de la imagen antigua
                    memoryCacheKey(newFileUri.toString() + System.currentTimeMillis())
                    diskCacheKey(newFileUri.toString() + System.currentTimeMillis())
                }

                // 7. Guardar el URI (como String) de la *copia interna* en el ViewModel
                viewModel.updateProfileImage(newFileUri.toString())

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Error al guardar la imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }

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

        // Observar la imagen de perfil actual para mostrarla
        viewModel.profileImageUri.observe(viewLifecycleOwner) { uriString ->
            if (uriString != null) {
                binding.profileImageEdit.load(Uri.parse(uriString)) {
                    placeholder(R.drawable.baseline_account_circle_24)
                    error(R.drawable.baseline_account_circle_24)
                }
            } else {
                binding.profileImageEdit.setImageResource(R.drawable.baseline_account_circle_24)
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

        // Listener para el botón de cambiar imagen
        binding.changeProfileImageButton.setOnClickListener {
            // Lanzar la galería
            galleryLauncher.launch("image/*")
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