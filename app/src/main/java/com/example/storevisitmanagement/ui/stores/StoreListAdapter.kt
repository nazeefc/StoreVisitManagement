package com.example.storevisitmanagement.ui.stores

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.storevisitmanagement.data.remote.model.StoreDto
import com.example.storevisitmanagement.databinding.ItemStoreBinding

class StoreListAdapter(
    private val onStoreClick: (StoreDto) -> Unit
) : ListAdapter<StoreDto, StoreListAdapter.StoreViewHolder>(StoreDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoreViewHolder {
        val binding = ItemStoreBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StoreViewHolder(binding, onStoreClick)
    }

    override fun onBindViewHolder(holder: StoreViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewDetachedFromWindow(holder: StoreViewHolder) {
        holder.resetAnimation()
        super.onViewDetachedFromWindow(holder)
    }

    override fun onViewRecycled(holder: StoreViewHolder) {
        holder.resetAnimation()
        super.onViewRecycled(holder)
    }

    class StoreViewHolder(
        private val binding: ItemStoreBinding,
        private val onStoreClick: (StoreDto) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        private val animationTarget: View = binding.root.getChildAt(0)

        fun resetAnimation() {
            animationTarget.animate().cancel()
            animationTarget.scaleX = 1f
            animationTarget.scaleY = 1f
            animationTarget.alpha = 1f
        }

        fun bind(store: StoreDto) {
            resetAnimation()
            binding.tvStoreName.text = store.name
            binding.tvStoreCode.text = store.code
            binding.tvStoreAddress.text = store.address

            binding.root.setOnTouchListener { _, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                            animationTarget.animate().scaleX(0.97f).scaleY(0.97f).setDuration(100).start()
                        }
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                            animationTarget.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                        }
                    }
                }
                false
            }

            binding.root.setOnClickListener {
                onStoreClick(store)
            }
        }
    }

    class StoreDiffCallback : DiffUtil.ItemCallback<StoreDto>() {
        override fun areItemsTheSame(oldItem: StoreDto, newItem: StoreDto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: StoreDto, newItem: StoreDto): Boolean {
            return oldItem == newItem
        }
    }
}
