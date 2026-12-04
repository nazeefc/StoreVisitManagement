package com.example.storevisitmanagement.ui.tasks

import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.storevisitmanagement.data.local.entity.PhotoEntity
import com.example.storevisitmanagement.databinding.ItemPhotoThumbBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PhotoAdapter(
    private val viewLifecycleOwner: LifecycleOwner,
    private val onPhotoClick: (PhotoEntity) -> Unit,
    private val onDeletePhoto: (PhotoEntity) -> Unit
) : ListAdapter<PhotoEntity, PhotoAdapter.PhotoViewHolder>(PhotoDiffCallback()) {

    private val animatedPhotoIds = mutableSetOf<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val binding = ItemPhotoThumbBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PhotoViewHolder(binding, viewLifecycleOwner, onPhotoClick, onDeletePhoto)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val photo = getItem(position)
        holder.bind(photo, animatedPhotoIds.add(photo.id))
    }

    override fun onViewDetachedFromWindow(holder: PhotoViewHolder) {
        holder.resetAnimation()
        super.onViewDetachedFromWindow(holder)
    }

    override fun onViewRecycled(holder: PhotoViewHolder) {
        holder.cancelLoad()
        super.onViewRecycled(holder)
    }

    class PhotoViewHolder(
        private val binding: ItemPhotoThumbBinding,
        private val viewLifecycleOwner: LifecycleOwner,
        private val onPhotoClick: (PhotoEntity) -> Unit,
        private val onDeletePhoto: (PhotoEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private var loadJob: Job? = null

        fun resetAnimation() {
            binding.ivPhotoThumb.animate().cancel()
            binding.ivPhotoThumb.scaleX = 1f
            binding.ivPhotoThumb.scaleY = 1f
            binding.ivPhotoThumb.alpha = 1f
        }

        fun cancelLoad() {
            loadJob?.cancel()
            loadJob = null
            binding.ivPhotoThumb.setImageDrawable(null)
            binding.tvPhotoSyncBadge.text = ""
            resetAnimation()
        }

        fun bind(photo: PhotoEntity, shouldAnimateEntrance: Boolean) {
            resetAnimation()
            binding.ivPhotoThumb.setImageDrawable(null)
            loadJob?.cancel()

            // Bind Photo Sync Badge
            when (photo.syncStatus) {
                "SYNCED" -> {
                    binding.tvPhotoSyncBadge.text = "Synced"
                    binding.tvPhotoSyncBadge.setTextColor(Color.parseColor("#059669"))
                    binding.tvPhotoSyncBadge.setBackgroundColor(Color.parseColor("#D1FAE5"))
                }
                "FAILED" -> {
                    binding.tvPhotoSyncBadge.text = "Failed"
                    binding.tvPhotoSyncBadge.setTextColor(Color.parseColor("#DC2626"))
                    binding.tvPhotoSyncBadge.setBackgroundColor(Color.parseColor("#FEE2E2"))
                }
                else -> {
                    binding.tvPhotoSyncBadge.text = "Pending"
                    binding.tvPhotoSyncBadge.setTextColor(Color.parseColor("#D97706"))
                    binding.tvPhotoSyncBadge.setBackgroundColor(Color.parseColor("#FEF3C7"))
                }
            }

            if (shouldAnimateEntrance && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                binding.ivPhotoThumb.alpha = 0f
                binding.ivPhotoThumb.scaleX = 0.8f
                binding.ivPhotoThumb.scaleY = 0.8f
                binding.ivPhotoThumb.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(250).start()
            }

            loadJob = viewLifecycleOwner.lifecycleScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        val file = File(photo.localFilePath)
                        if (file.exists()) {
                            val options = BitmapFactory.Options().apply {
                                inSampleSize = 4
                            }
                            BitmapFactory.decodeFile(file.absolutePath, options)
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        null
                    }
                }

                if (bitmap != null) {
                    binding.ivPhotoThumb.setImageBitmap(bitmap)
                } else {
                    binding.ivPhotoThumb.setImageResource(android.R.drawable.ic_menu_report_image)
                }
            }

            binding.root.setOnClickListener {
                onPhotoClick(photo)
            }

            binding.btnDeletePhoto.setOnClickListener {
                onDeletePhoto(photo)
            }
        }
    }

    class PhotoDiffCallback : DiffUtil.ItemCallback<PhotoEntity>() {
        override fun areItemsTheSame(oldItem: PhotoEntity, newItem: PhotoEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PhotoEntity, newItem: PhotoEntity): Boolean {
            return oldItem == newItem
        }
    }
}
