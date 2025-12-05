package com.example.gproject.ui.recipe

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gproject.databinding.FragmentRecipeBinding
import com.example.gproject.data.RecipeScore

class RecipeFragment : Fragment() {

    private var _binding: FragmentRecipeBinding? = null
    private val binding get() = _binding!!

    private lateinit var recipeViewModel: RecipeViewModel
    private lateinit var recipeAdapter: RecipeAdapter

    private var originalList: List<RecipeScore> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        recipeViewModel = ViewModelProvider(this).get(RecipeViewModel::class.java)
        _binding = FragmentRecipeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchListener()
        setupResultListener() // 재료 탭에서 넘어온 데이터 처리

        observeViewModel()
    }

    private fun observeViewModel() {
        recipeViewModel.scoredRecipes.observe(viewLifecycleOwner) { scoredRecipeList ->
            originalList = scoredRecipeList

            val currentQuery = binding.searchBar.editTextSearch.text.toString().trim()
            filterList(currentQuery)
        }

        recipeViewModel.loadAndScoreRecipes()
    }

    private fun setupResultListener() {
        parentFragmentManager.setFragmentResultListener("recipe_request", viewLifecycleOwner) { _, bundle ->
            val query = bundle.getString("searchQuery")
            if (!query.isNullOrEmpty()) {
                binding.searchBar.editTextSearch.setText(query)
                binding.searchBar.editTextSearch.clearFocus()
            }
        }
    }

    private fun setupSearchListener() {
        binding.searchBar.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterList(s.toString().trim())
            }
        })
    }

    private fun filterList(query: String) {
        val filteredList = if (query.isEmpty()) {
            originalList // 검색어 없으면 전체 목록
        } else {
            originalList.filter { recipeScore ->
                // 제목 서치
                val matchTitle = recipeScore.recipe.title.contains(query, ignoreCase = true)

                // 재료 서치
                val matchIngredient = recipeScore.recipe.ingredients_list.any {
                    it.name.contains(query, ignoreCase = true)
                }

                matchTitle || matchIngredient
            }
        }
        recipeAdapter.updateList(filteredList)
    }
    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter(requireContext(), emptyList())
        binding.recyclerViewRecipes.apply {
            adapter = recipeAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    override fun onPause() {
        super.onPause()
        // 탭 떠날 때 검색창 초기화
        binding.searchBar.editTextSearch.setText("")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}