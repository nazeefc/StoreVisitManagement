package com.example.storevisitmanagement.ui.tasks

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import android.view.animation.AccelerateDecelerateInterpolator
import com.example.storevisitmanagement.data.local.entity.PhotoEntity
import com.example.storevisitmanagement.data.local.entity.TaskEntity
import com.example.storevisitmanagement.databinding.ItemTaskBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TaskListAdapter(
    private val viewLifecycleOwner: androidx.lifecycle.LifecycleOwner,
    private val onToggleComplete: (TaskEntity, Boolean) -> Unit,
    private val onEdit: (TaskEntity) -> Unit,
    private val onDelete: (TaskEntity) -> Unit,
    private val onAddPhoto: (TaskEntity) -> Unit,
    private val onPhotoClick: (PhotoEntity) -> Unit,
    private val onDeletePhoto: (PhotoEntity) -> Unit,
    private val getPhotosFlow: (String) -> Flow<List<PhotoEntity>>
) : ListAdapter<TaskEntity, TaskListAdapter.TaskViewHolder>(TaskDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding, viewLifecycleOwner, onToggleComplete, onEdit, onDelete, onAddPhoto, onPhotoClick, onDeletePhoto, getPhotosFlow)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewDetachedFromWindow(holder: TaskViewHolder) {
        holder.resetAnimations()
        super.onViewDetachedFromWindow(holder)
    }

    override fun onViewRecycled(holder: TaskViewHolder) {
        holder.cancelLoad()
        super.onViewRecycled(holder)
    }

    class TaskViewHolder(
        private val binding: ItemTaskBinding,
        private val viewLifecycleOwner: androidx.lifecycle.LifecycleOwner,
        private val onToggleComplete: (TaskEntity, Boolean) -> Unit,
        private val onEdit: (TaskEntity) -> Unit,
        private val onDelete: (TaskEntity) -> Unit,
        private val onAddPhoto: (TaskEntity) -> Unit,
        private val onPhotoClick: (PhotoEntity) -> Unit,
        private val onDeletePhoto: (PhotoEntity) -> Unit,
        private val getPhotosFlow: (String) -> Flow<List<PhotoEntity>>
    ) : RecyclerView.ViewHolder(binding.root) {

        internal var boundTaskId: String? = null
            private set

        private val context = binding.root.context
        private val photoAdapter = PhotoAdapter(viewLifecycleOwner, onPhotoClick, onDeletePhoto)
        private var currentJob: kotlinx.coroutines.Job? = null

        init {
            binding.rvTaskPhotos.apply {
                layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
                itemAnimator = ChildContentItemAnimator(scaleTo = 0.78f).apply {
                    removeDuration = 220L
                    moveDuration = 220L
                }
                adapter = photoAdapter
            }
        }

        fun resetAnimations() {
            listOf(
                binding.cbTaskComplete,
                binding.btnAddPhoto,
                binding.btnEditTask,
                binding.btnDeleteTask
            ).forEach { animatedView ->
                animatedView.animate().cancel()
                animatedView.scaleX = 1f
                animatedView.scaleY = 1f
                animatedView.alpha = 1f
            }
        }

        fun cancelLoad() {
            currentJob?.cancel()
            currentJob = null
            photoAdapter.submitList(emptyList())
            resetAnimations()
        }

        fun bind(task: TaskEntity) {
            resetAnimations()
            boundTaskId = task.id
            binding.tvTaskTitle.text = task.title
            binding.tvTaskCategory.text = task.category
            binding.tvTaskDescription.text = task.description
            binding.tvTaskDescription.visibility = if (task.description.isBlank()) android.view.View.GONE else android.view.View.VISIBLE

            // Bind Sync Status Badge
            when (task.syncStatus) {
                "SYNCED" -> {
                    binding.tvSyncStatus.text = "Synced"
                    binding.tvSyncStatus.setTextColor(Color.parseColor("#059669"))
                    binding.tvSyncStatus.setBackgroundColor(Color.parseColor("#D1FAE5"))
                }
                "FAILED" -> {
                    binding.tvSyncStatus.text = "Sync Failed"
                    binding.tvSyncStatus.setTextColor(Color.parseColor("#DC2626"))
                    binding.tvSyncStatus.setBackgroundColor(Color.parseColor("#FEE2E2"))
                }
                else -> {
                    binding.tvSyncStatus.text = "Pending Sync"
                    binding.tvSyncStatus.setTextColor(Color.parseColor("#D97706"))
                    binding.tvSyncStatus.setBackgroundColor(Color.parseColor("#FEF3C7"))
                }
            }

            binding.cbTaskComplete.setOnCheckedChangeListener(null)
            binding.cbTaskComplete.isChecked = task.isCompleted

            binding.cbTaskComplete.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                    binding.cbTaskComplete.animate().scaleX(1.3f).scaleY(1.3f).setDuration(150).withEndAction {
                        binding.cbTaskComplete.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                    }.start()
                }
                onToggleComplete(task, isChecked)
            }

            val clickAnimator = View.OnClickListener { v ->
                if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).withEndAction {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
                    }.start()
                }
                when (v.id) {
                    binding.btnAddPhoto.id -> onAddPhoto(task)
                    binding.btnEditTask.id -> onEdit(task)
                    binding.btnDeleteTask.id -> onDelete(task)
                }
            }

            binding.btnAddPhoto.setOnClickListener(clickAnimator)
            binding.btnEditTask.setOnClickListener(clickAnimator)
            binding.btnDeleteTask.setOnClickListener(clickAnimator)

            // Cancel previous collection job if view holder is recycled or rebound
            currentJob?.cancel()
            currentJob = viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    getPhotosFlow(task.id).collect { photos ->
                        photoAdapter.submitList(photos)
                    }
                }
            }
        }
    }

    class TaskDiffCallback : DiffUtil.ItemCallback<TaskEntity>() {
        override fun areItemsTheSame(oldItem: TaskEntity, newItem: TaskEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: TaskEntity, newItem: TaskEntity): Boolean {
            return oldItem == newItem
        }
    }
}

class ChildContentItemAnimator(
    private val slideLeftFraction: Float = 0f,
    private val scaleTo: Float = 0.84f
) : DefaultItemAnimator() {

    private val activeContentAnimations = mutableMapOf<RecyclerView.ViewHolder, View>()
    private val successfulTaskDeletionIds = mutableSetOf<String>()

    fun markSuccessfulTaskDeletion(taskId: String) {
        successfulTaskDeletionIds += taskId
    }

    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        val isPhotoRemoval = holder !is TaskListAdapter.TaskViewHolder
        val isSuccessfulTaskDeletion = (holder as? TaskListAdapter.TaskViewHolder)
            ?.boundTaskId
            ?.let(successfulTaskDeletionIds::remove) == true
        val scheduled = super.animateRemove(holder)
        if (!scheduled || (!isPhotoRemoval && !isSuccessfulTaskDeletion) ||
            !ValueAnimator.areAnimatorsEnabled()
        ) {
            return scheduled
        }

        val content = (holder.itemView as? ViewGroup)?.getChildAt(0)
        if (content == null) return scheduled
        cancelContentAnimation(holder)
        content.translationX = 0f
        content.scaleX = 1f
        content.scaleY = 1f
        content.alpha = 1f
        activeContentAnimations[holder] = content

        content.animate()
            .translationX(-holder.itemView.width * slideLeftFraction)
            .scaleX(scaleTo)
            .scaleY(scaleTo)
            .alpha(0f)
            .setDuration(removeDuration)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    content.animate().setListener(null)
                    resetContent(content)
                    if (activeContentAnimations[holder] === content) {
                        activeContentAnimations.remove(holder)
                    }
                }
            })
            .start()

        return scheduled
    }

    override fun endAnimation(item: RecyclerView.ViewHolder) {
        cancelContentAnimation(item)
        super.endAnimation(item)
    }

    override fun endAnimations() {
        activeContentAnimations.keys.toList().forEach(::cancelContentAnimation)
        super.endAnimations()
    }

    private fun cancelContentAnimation(holder: RecyclerView.ViewHolder) {
        val content = activeContentAnimations.remove(holder) ?: return
        content.animate().cancel()
        content.animate().setListener(null)
        resetContent(content)
    }

    private fun resetContent(content: View) {
        content.translationX = 0f
        content.scaleX = 1f
        content.scaleY = 1f
        content.alpha = 1f
    }
}
