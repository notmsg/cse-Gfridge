package com.example.gproject.ui.ingredient

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.gproject.data.Ingredient
import com.example.gproject.databinding.ItemIngredientBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// 화면에 보여주는 역할
class IngredientAdapter(
    private val onEditClicked: (Ingredient) -> Unit,
    private val onCookClicked: (Ingredient) -> Unit,
    private val onDeleteClicked: (Ingredient) -> Unit
) : ListAdapter<Ingredient, IngredientAdapter.IngredientViewHolder>(IngredientDiffCallback()) {

    private val expandedItemIds: MutableSet<String> = mutableSetOf()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IngredientViewHolder {
        val binding = ItemIngredientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IngredientViewHolder(binding)
    }

    override fun onBindViewHolder(holder: IngredientViewHolder, position: Int) {
        val ingredient = getItem(position)
        holder.bind(ingredient)
    }

    inner class IngredientViewHolder(private val binding: ItemIngredientBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(ingredient: Ingredient) {
            binding.itemName.text = ingredient.name

            val displayDate = ingredient.expiration_date?.let {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(it)
            } ?: "날짜 없음" // 날짜가 null일 경우를 대비
            binding.itemDetails.text = "${ingredient.quantity}개 / $displayDate"

            checkExpiration(ingredient)

            val isExpanded = expandedItemIds.contains(ingredient.ingredient_id)
            binding.expandableLayout.visibility = if (isExpanded) View.VISIBLE else View.GONE

            binding.root.setOnClickListener {
                if (isExpanded) {
                    expandedItemIds.remove(ingredient.ingredient_id)
                } else {
                    expandedItemIds.add(ingredient.ingredient_id)
                }
                notifyItemChanged(adapterPosition)
            }

            binding.editButton.setOnClickListener { onEditClicked(ingredient) }
            binding.cookButton.setOnClickListener { onCookClicked(ingredient) }
            binding.deleteButton.setOnClickListener { onDeleteClicked(ingredient) }
        }

        private fun checkExpiration(ingredient: Ingredient) {
            val expirationDate = ingredient.expiration_date ?: return

            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time

            // 유통기한이 오늘 이전이면 취소선 적용
            if (expirationDate.before(today)) {
                binding.itemName.paintFlags = binding.itemName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.itemDetails.paintFlags = binding.itemDetails.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.itemName.paintFlags = binding.itemName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.itemDetails.paintFlags = binding.itemDetails.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
        }
    }
}

class IngredientDiffCallback : DiffUtil.ItemCallback<Ingredient>() {
    override fun areItemsTheSame(oldItem: Ingredient, newItem: Ingredient): Boolean {
        return oldItem.ingredient_id == newItem.ingredient_id
    }

    override fun areContentsTheSame(oldItem: Ingredient, newItem: Ingredient): Boolean {
        return oldItem == newItem
    }
}