package com.example.gproject.ui.ingredient

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels

import androidx.lifecycle.ViewModelProvider
import android.text.Editable
import android.text.TextWatcher
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gproject.data.Ingredient
import com.example.gproject.databinding.FragmentIngredientBinding
import com.example.gproject.R
import android.app.DatePickerDialog
import androidx.appcompat.app.AlertDialog
import androidx.navigation.fragment.findNavController
import com.example.gproject.databinding.DialogAddIngredientBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class IngredientFragment : Fragment() {
    private var _binding: FragmentIngredientBinding? = null
    private val binding get() = _binding!!

    private val viewModel: IngredientViewModel by viewModels()
    private lateinit var ingredientAdapter: IngredientAdapter
    private var originalList: List<Ingredient> = emptyList()
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentIngredientBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchListener()
        observeViewModel()
    }
    private fun setupSearchListener() {
        binding.searchBar.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val searchText = s.toString().trim()
                filterList(searchText) // 글자 칠 때마다 필터링 실행
            }
        })
    }

    private fun filterList(query: String) {
        val filteredList = if (query.isEmpty()) {
            originalList
        } else {
            originalList.filter { ingredient ->
                ingredient.name.contains(query, ignoreCase = true)
            }
        }
        ingredientAdapter.submitList(filteredList)
    }
    private fun showEditIngredientDialog(ingredientToEdit: Ingredient) {
        val dialogBinding = DialogAddIngredientBinding.inflate(layoutInflater)

        // 기존 날짜 저장
        var chosenDate: Date? = ingredientToEdit.expiration_date

        dialogBinding.editTextName.setText(ingredientToEdit.name)
        dialogBinding.editTextQuantity.setText(ingredientToEdit.quantity.toString())

        val displayDate = chosenDate?.let {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(it)
        } ?: ""
        dialogBinding.editTextExpirationDate.setText(displayDate)

        setupDatePicker(dialogBinding, chosenDate) { newDate ->
            chosenDate = newDate
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("재료 수정")
            .setView(dialogBinding.root)
            .setPositiveButton("수정", null)
            .setNegativeButton("취소", null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                if (validateInput(dialogBinding)) {
                    val updatedIngredient = Ingredient(
                        ingredient_id = ingredientToEdit.ingredient_id,
                        name = dialogBinding.editTextName.text.toString(),
                        quantity = dialogBinding.editTextQuantity.text.toString().toInt(),
                        expiration_date = chosenDate
                    )
                    viewModel.editIngredient(updatedIngredient) // ViewModel로 전달
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    private fun setupDatePicker(
        dialogBinding: DialogAddIngredientBinding,
        initialDate: Date?, // 기존 날짜
        onDateSelected: (Date) -> Unit // 날짜가 선택되면 그 Date를 전달할 콜백
    ) {
        val calendar = Calendar.getInstance().apply {
            initialDate?.let { time = it }
        }
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        dialogBinding.editTextExpirationDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                // 새 날짜가 선택 시 콜백
                val selectedCalendar = Calendar.getInstance().apply {
                    set(selectedYear, selectedMonth, selectedDay)
                }
                val newDate = selectedCalendar.time

                onDateSelected(newDate)

                val date = "$selectedYear-${selectedMonth + 1}-$selectedDay"
                dialogBinding.editTextExpirationDate.setText(date)
                dialogBinding.textInputLayoutExpirationDate.error = null
            },
                year, month, day
            ).show()
        }
    }
    private fun validateInput(dialogBinding: DialogAddIngredientBinding): Boolean {
        val name = dialogBinding.editTextName.text.toString()
        val quantity = dialogBinding.editTextQuantity.text.toString().toIntOrNull()
        val expirationDate = dialogBinding.editTextExpirationDate.text.toString()

        dialogBinding.textInputLayoutName.error = null
        dialogBinding.textInputLayoutQuantity.error = null
        dialogBinding.textInputLayoutExpirationDate.error = null

        var isValid = true

        if (name.isBlank()) {
            dialogBinding.textInputLayoutName.error = "재료 이름을 입력해주세요."
            isValid = false
        }
        if (quantity == null || quantity == 0) {
            dialogBinding.textInputLayoutQuantity.error = "수량을 1 이상 입력해주세요."
            isValid = false
        }
        if (expirationDate.isEmpty()) {
            dialogBinding.textInputLayoutExpirationDate.error = "유통기한을 선택해주세요."
            isValid = false
        }
        return isValid
    }

    private fun setupRecyclerView() {
        ingredientAdapter = IngredientAdapter(
            onEditClicked = { ingredient ->
                showEditIngredientDialog(ingredient)
            },
            onCookClicked = { ingredient ->
                val bundle = Bundle().apply {
                    putString("searchQuery", ingredient.name)
                }
                parentFragmentManager.setFragmentResult("recipe_request", bundle)

                val bottomNav = activity?.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.nav_view)
                bottomNav?.selectedItemId = R.id.navigation_recipe
            },
            onDeleteClicked = { ingredient ->
                viewModel.removeIngredient(ingredient)
            }
        )

        binding.recyclerViewIngredients.apply {
            adapter = ingredientAdapter
            layoutManager = LinearLayoutManager(context)
        }
    }

    private fun observeViewModel() {
        viewModel.ingredients.observe(viewLifecycleOwner) { ingredients ->
            originalList = ingredients

            val currentSearchText = binding.searchBar.editTextSearch.text.toString().trim()
            filterList(currentSearchText)
        }
    }
    override fun onPause() {
        super.onPause()
        // 검색창의 텍스트를 강제로 비워줌
        binding.searchBar.editTextSearch.setText("")
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
