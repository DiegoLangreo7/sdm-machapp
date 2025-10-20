package com.example.machapp.workout

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.machapp.MachApp
import com.example.machapp.R

class WorkOutFragment : Fragment() {

    private lateinit var recyclerVertical: RecyclerView
    private lateinit var groupAdapter: WorkOutGroupAdapter

    private val viewModel: WorkOutViewModel by viewModels {
        WorkOutModelFactory((requireActivity().application as MachApp).database.workOutDao())
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_work_out, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerVertical = view.findViewById(R.id.recyclerTypeWorkOut)
        recyclerVertical.layoutManager = LinearLayoutManager(requireContext())

        groupAdapter = WorkOutGroupAdapter(
            onItemClick = { item ->
                Toast.makeText(requireContext(), "Seleccionado: ${item.workOutName}", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerVertical.adapter = groupAdapter

        // Observar los datos de la BD ya agrupados
        viewModel.groups.observe(viewLifecycleOwner) { grouped ->
            groupAdapter.submitGroups(grouped)
        }

        // Cargar desde Room
        viewModel.loadFromDb()
    }
}