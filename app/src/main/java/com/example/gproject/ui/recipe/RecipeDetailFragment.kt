package com.example.gproject.ui.recipe

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.gproject.data.Recipe
import com.example.gproject.data.RecipeRepository
import com.example.gproject.databinding.FragmentRecipeDetailBinding

class RecipeDetailFragment : Fragment() {

    private var _binding: FragmentRecipeDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecipeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()

    val recipeId = arguments?.getString("recipeId")

        if (recipeId != null) {
            val recipe = RecipeRepository.cachedRecipes.find { it.id == recipeId }

            if (recipe != null) {
                bindRecipeData(recipe)
            } else {
                binding.tvDetailTitle.text = "레시피를 찾을 수 없습니다."
            }
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun bindRecipeData(recipe: Recipe) {
        binding.collapsingToolbar.title = recipe.title
        binding.tvDetailTitle.text = recipe.title
        binding.tvDetailSummary.text = "${recipe.time} · ${recipe.difficulty}"
        binding.tvRecipeSteps.text = recipe.steps

        // 재료 뷰 초기화
        binding.llOwnedIngredients.removeAllViews()
        binding.llMissingIngredients.removeAllViews()

        val myIngredients = RecipeRepository.myIngredientNames
        val categoryMap = RecipeRepository.cachedCategoryMap

        recipe.ingredients_list.forEach { needed ->
            val hasIngredient = myIngredients.any { myItem ->
                myItem.contains(needed.name, ignoreCase = true) || needed.name.contains(myItem, ignoreCase = true)
            }

            var isSubstitute = false
            if (!hasIngredient) {
                val neededCategory = categoryMap[needed.name]
                isSubstitute = myIngredients.any { myItem ->
                    val myCategory = categoryMap[myItem]
                    myCategory != null && myCategory == neededCategory && !needed.is_essential
                }
            }

            val textView = TextView(requireContext()).apply {
                textSize = 16f
                setPadding(8, 8, 8, 8)
                setTextColor(Color.BLACK)
            }

            if (hasIngredient) {
                // 보유 중
                textView.text = "${needed.name} (${needed.amount})"
                binding.llOwnedIngredients.addView(textView)
            } else if (isSubstitute) {
                // 대체 가능
                textView.text = "${needed.name} (대체 가능)"
                binding.llOwnedIngredients.addView(textView)
            } else {
                // 부족함
                textView.text = "${needed.name} (${needed.amount})"
                binding.llMissingIngredients.addView(textView)
            }
        }

        com.bumptech.glide.Glide.with(this)
            .load(recipe.imageUrl)
            .into(binding.ivDetailImage)

    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}