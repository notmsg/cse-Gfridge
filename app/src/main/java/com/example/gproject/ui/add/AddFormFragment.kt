package com.example.gproject.ui.add

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.gproject.databinding.FragmentAddFormBinding
import java.util.Calendar
import com.example.gproject.ui.add.AddViewModel
import java.util.Date
import com.example.gproject.data.RecipeRepository // [필수 Import] 리포지토리
class AddFormFragment : Fragment() {

    private var _binding: FragmentAddFormBinding? = null
    private val binding get() = _binding!!

    // include된 레이아웃의 뷰에 쉽게 접근하기 위한 편의 속성
    private val formBinding get() = binding.dialogAddIngredient

    private val addViewModel: AddViewModel by viewModels()
    private var selectedExpirationDate: Date? = null
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDatePicker()



        binding.buttonSave.setOnClickListener {
            if (validateInput()) {
                val name = formBinding.editTextName.text.toString()

                // [핵심 변경] 사용자가 입력한 게 아니라, 리포지토리에서 찾아서 저장
                // 만약 맵에 없으면 "기타"로 저장
                val category = RecipeRepository.cachedCategoryMap[name] ?: "기타"

                val quantity = formBinding.editTextQuantity.text.toString().toInt()

                // 뷰모델에 전달 (사용자는 카테고리를 입력 안 했지만, DB에는 "기타"나 "채소"가 들어감)
                addViewModel.addIngredient(name, category, quantity, selectedExpirationDate)

                findNavController().popBackStack()
            }
        }
    }

    private fun setupDatePicker() {
        formBinding.editTextExpirationDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    val selectedCalendar = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                    }

                    selectedExpirationDate = selectedCalendar.time

                    val dateString = "$year-${month + 1}-$day"
                    formBinding.editTextExpirationDate.setText(dateString)
                    formBinding.textInputLayoutExpirationDate.error = null
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun validateInput(): Boolean {
        val name = formBinding.editTextName.text.toString()
        val quantity = formBinding.editTextQuantity.text.toString().toIntOrNull()
        val expirationDate = formBinding.editTextExpirationDate.text.toString()

        formBinding.textInputLayoutName.error = null
        formBinding.textInputLayoutQuantity.error = null
        formBinding.textInputLayoutExpirationDate.error = null

        var isValid = true

        if (name.isBlank()) {
            formBinding.textInputLayoutName.error = "재료 이름을 입력해주세요."
            isValid = false
        }
        if (quantity == null || quantity == 0) {
            formBinding.textInputLayoutQuantity.error = "수량을 1 이상 입력해주세요."
            isValid = false
        }
        if (expirationDate.isEmpty()) {
            formBinding.textInputLayoutExpirationDate.error = "유통기한을 선택해주세요."
            isValid = false
        }
        return isValid
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}