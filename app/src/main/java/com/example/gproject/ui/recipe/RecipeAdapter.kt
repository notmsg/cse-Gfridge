package com.example.gproject.ui.recipe

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import androidx.navigation.findNavController
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.gproject.R
import com.example.gproject.data.RecipeScore
import com.example.gproject.databinding.ItemListRecipeBinding
import com.example.gproject.data.HookType
import com.example.gproject.ui.recipe.RecipeDetailFragment
class RecipeAdapter(
    private val context: Context,
    private var recipeList: List<RecipeScore>
) : RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder>() {

    inner class RecipeViewHolder(val binding: ItemListRecipeBinding) :
        RecyclerView.ViewHolder(binding.root) {


        init {
            binding.root.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val clickedRecipe = recipeList[position]

                    val bundle = Bundle().apply {
                        putString("recipeId", clickedRecipe.recipe.id)
                    }

                    it.findNavController().navigate(R.id.action_recipeFragment_to_recipeDetailFragment, bundle)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecipeViewHolder {
        val binding = ItemListRecipeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecipeViewHolder(binding)
    }


    override fun onBindViewHolder(holder: RecipeViewHolder, position: Int) {
        // 현재 위치(position)에 해당하는 레시피 데이터
        val recipeScore = recipeList[position]
        val recipe = recipeScore.recipe

        // --- 1. 데이터 바인딩 ---
        holder.binding.tvRecipeTitle.text = recipe.title
        holder.binding.tvRecipeInfo.text = "${recipe.time} · ${recipe.difficulty}"
        holder.binding.tvRecipeHook.text = recipeScore.hookMessage

        Glide.with(context)
            .load(recipe.imageUrl)
            .into(holder.binding.ivRecipeImage)


        val tagColorRes = when (recipeScore.hookType) {
            HookType.OK -> R.color.hook_green_ok
            HookType.WARN -> R.color.hook_yellow_warn
            HookType.SUBSTITUTE -> R.color.hook_blue_substitute
        }

        val tagColor = ContextCompat.getColor(context, tagColorRes)

        holder.binding.tvRecipeHook.backgroundTintList = ColorStateList.valueOf(tagColor)
    }

    override fun getItemCount(): Int {
        return recipeList.size
    }

    fun updateList(newList: List<RecipeScore>) {
        recipeList = newList
        notifyDataSetChanged()
    }
}