package com.example.storevisitmanagement.ui.tasks

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.core.view.doOnPreDraw
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storevisitmanagement.R
import com.example.storevisitmanagement.data.local.entity.PhotoEntity
import com.example.storevisitmanagement.data.local.entity.TaskEntity
import com.example.storevisitmanagement.databinding.DialogPhotoPreviewBinding
import com.example.storevisitmanagement.databinding.DialogTaskEditBinding
import com.example.storevisitmanagement.databinding.FragmentTaskListBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.example.storevisitmanagement.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class TaskListFragment : Fragment() {
    private var _binding: FragmentTaskListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TaskViewModel by viewModels()
    private lateinit var taskAdapter: TaskListAdapter
    private lateinit var taskItemAnimator: ChildContentItemAnimator
    private var latestTaskListState: TaskListUiState? = null
    private var emptyStateGeneration = 0
    private val pendingTaskDeletionIds = mutableSetOf<String>()
    private val successfulTaskDeletionIds = mutableSetOf<String>()

    private var pendingCaptureFile: File? = null
    private var pendingCaptureUri: Uri? = null
    private var pendingTaskId: String? = null
    private val handledCompletionActionByTask = mutableMapOf<String, String>()
    private val completionCelebrationMutex = Mutex()

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCaptureFile
        val taskId = pendingTaskId
        if (success && file != null && taskId != null && file.exists()) {
            viewLifecycleOwner.lifecycleScope.launch {
                val compressedPath = ImageUtils.compressAndSaveImage(requireContext(), file)
                if (compressedPath != null) {
                    try {
                        viewModel.saveCapturedPhoto(taskId, compressedPath)
                        Snackbar.make(binding.root, "Photo attached successfully", Snackbar.LENGTH_SHORT)
                            .setAnchorView(binding.fabAddTask)
                            .show()
                    } catch (e: Exception) {
                        try { File(compressedPath).delete() } catch (_: Exception) {}
                        Snackbar.make(binding.root, "Failed to save photo reference: ${e.message}", Snackbar.LENGTH_LONG)
                            .setAnchorView(binding.fabAddTask)
                            .show()
                    }
                } else {
                    Snackbar.make(binding.root, "Failed to process captured image", Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.fabAddTask)
                        .show()
                }
                pendingCaptureFile = null
                pendingCaptureUri = null
                pendingTaskId = null
            }
        } else {
            if (file != null && file.exists()) {
                try { file.delete() } catch (_: Exception) {}
            }
            pendingCaptureFile = null
            pendingCaptureUri = null
            pendingTaskId = null
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTaskListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState != null) {
            val filePath = savedInstanceState.getString("pending_capture_filepath")
            if (filePath != null) {
                pendingCaptureFile = File(filePath)
                pendingCaptureUri = ImageUtils.createTempImageUri(requireContext(), pendingCaptureFile!!)
            }
            pendingTaskId = savedInstanceState.getString("pending_task_id")
        }

        val storeId = arguments?.getString("storeId") ?: ""
        val storeName = arguments?.getString("storeName") ?: ""
        val storeCode = arguments?.getString("storeCode") ?: ""

        binding.tvStoreHeaderName.text = storeName
        binding.tvStoreHeaderCode.text = storeCode

        viewModel.initStore(storeId)

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
            binding.fabAddTask.scaleX = 0f
            binding.fabAddTask.scaleY = 0f
            binding.fabAddTask.animate().scaleX(1f).scaleY(1f).setDuration(300).setStartDelay(200).setInterpolator(android.view.animation.OvershootInterpolator()).start()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingCaptureFile?.let { outState.putString("pending_capture_filepath", it.absolutePath) }
        outState.putString("pending_task_id", pendingTaskId)
    }

    private fun setupRecyclerView() {
        taskAdapter = TaskListAdapter(
            viewLifecycleOwner = viewLifecycleOwner,
            onToggleComplete = { task, isCompleted ->
                viewModel.toggleTaskCompletion(task, isCompleted)
            },
            onEdit = { task ->
                showEditTaskDialog(task)
            },
            onDelete = { task ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Task")
                    .setMessage("Are you sure you want to delete this task and its associated photo evidence?")
                    .setPositiveButton("Delete") { _, _ ->
                        pendingTaskDeletionIds += task.id
                        viewModel.deleteTask(task) { success, errorMsg ->
                            if (_binding == null) return@deleteTask
                            pendingTaskDeletionIds.remove(task.id)
                            if (success) {
                                successfulTaskDeletionIds += task.id
                                latestTaskListState?.let(::renderTaskListState)
                                Snackbar.make(binding.root, "Task deleted successfully", Snackbar.LENGTH_SHORT)
                                    .setAnchorView(binding.fabAddTask)
                                    .show()
                            } else {
                                successfulTaskDeletionIds.remove(task.id)
                                latestTaskListState?.let(::renderTaskListState)
                                Snackbar.make(binding.root, errorMsg ?: "Failed to delete task", Snackbar.LENGTH_LONG)
                                    .setAnchorView(binding.fabAddTask)
                                    .show()
                            }
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            onAddPhoto = { task ->
                launchCameraForTask(task)
            },
            onPhotoClick = { photo ->
                showPhotoPreview(photo)
            },
            onDeletePhoto = { photo ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Photo")
                    .setMessage("Are you sure you want to delete this photo evidence?")
                    .setPositiveButton("Delete") { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            try {
                                viewModel.deletePhoto(photo.id)
                                Snackbar.make(binding.root, "Photo removed", Snackbar.LENGTH_SHORT)
                                    .setAnchorView(binding.fabAddTask)
                                    .show()
                            } catch (e: Exception) {
                                Snackbar.make(binding.root, "Failed to remove photo: ${e.message}", Snackbar.LENGTH_LONG)
                                    .setAnchorView(binding.fabAddTask)
                                    .show()
                            }
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            getPhotosFlow = { taskId ->
                viewModel.getPhotosFlow(taskId)
            }
        )

        taskItemAnimator = ChildContentItemAnimator(slideLeftFraction = 0.22f).apply {
            removeDuration = 260L
            moveDuration = 240L
        }
        binding.rvTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            itemAnimator = taskItemAnimator
            adapter = taskAdapter
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                layoutAnimation = android.view.animation.LayoutAnimationController(
                    android.view.animation.AnimationUtils.loadAnimation(requireContext(), R.anim.slide_in_up),
                    0.1f
                )
            }
        }
    }

    private fun launchCameraForTask(task: TaskEntity) {
        try {
            val file = ImageUtils.createTempImageFile(requireContext())
            val uri = ImageUtils.createTempImageUri(requireContext(), file)
            pendingCaptureFile = file
            pendingCaptureUri = uri
            pendingTaskId = task.id
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            Snackbar.make(binding.root, "Unable to launch camera: ${e.message}", Snackbar.LENGTH_LONG)
                .setAnchorView(binding.fabAddTask)
                .show()
        }
    }

    private fun showPhotoPreview(photo: PhotoEntity) {
        val file = File(photo.localFilePath)
        if (!file.exists()) {
            Snackbar.make(binding.root, "Photo file is missing or deleted from storage.", Snackbar.LENGTH_LONG)
                .setAnchorView(binding.fabAddTask)
                .show()
            return
        }

        val dialogBinding = DialogPhotoPreviewBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            .setView(dialogBinding.root)
            .create()

        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 2
                    }
                    BitmapFactory.decodeFile(file.absolutePath, options)
                } catch (e: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                dialogBinding.ivFullPhoto.setImageBitmap(bitmap)
            }
        }

        dialog.setOnShowListener {
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                dialogBinding.root.scaleX = 0.8f
                dialogBinding.root.scaleY = 0.8f
                dialogBinding.root.alpha = 0f
                dialogBinding.root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(300)
                    .setInterpolator(android.view.animation.DecelerateInterpolator())
                    .start()
            }
        }

        dialogBinding.btnClosePreview.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { v ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).withEndAction {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }.start()
            }
            findNavController().popBackStack()
        }

        binding.fabAddTask.setOnClickListener { v ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).withEndAction {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }.start()
            }
            showEditTaskDialog(null)
        }

        val chipListener = View.OnClickListener { chip ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                chip.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100).withEndAction {
                    chip.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }.start()
            }
            pendingTaskDeletionIds.clear()
            when (chip.id) {
                R.id.chipAll -> viewModel.setFilter(TaskFilter.ALL)
                R.id.chipPending -> viewModel.setFilter(TaskFilter.PENDING)
                R.id.chipCompleted -> viewModel.setFilter(TaskFilter.COMPLETED)
            }
        }
        binding.chipAll.setOnClickListener(chipListener)
        binding.chipPending.setOnClickListener(chipListener)
        binding.chipCompleted.setOnClickListener(chipListener)
    }

    private fun showEditTaskDialog(existingTask: TaskEntity?) {
        val dialogBinding = DialogTaskEditBinding.inflate(layoutInflater)
        val isEditing = existingTask != null

        dialogBinding.tvDialogTitle.text = if (isEditing) "Edit Task" else "New Task"
        if (isEditing) {
            dialogBinding.etTaskTitle.setText(existingTask.title)
            dialogBinding.etTaskDescription.setText(existingTask.description)
            when (existingTask.category) {
                "MERCHANDISING" -> dialogBinding.rbMerchandising.isChecked = true
                "AUDIT" -> dialogBinding.rbAudit.isChecked = true
                else -> dialogBinding.rbInventory.isChecked = true
            }
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.setOnShowListener {
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                dialogBinding.root.scaleX = 0.85f
                dialogBinding.root.scaleY = 0.85f
                dialogBinding.root.alpha = 0f
                dialogBinding.root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(300)
                    .setInterpolator(android.view.animation.OvershootInterpolator(1.2f))
                    .start()
            }
        }

        val focusListener = View.OnFocusChangeListener { v, hasFocus ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                val scale = if (hasFocus) 1.01f else 1f
                v.animate().scaleX(scale).scaleY(scale).setDuration(150).start()
            }
        }
        dialogBinding.etTaskTitle.onFocusChangeListener = focusListener
        dialogBinding.etTaskDescription.onFocusChangeListener = focusListener

        dialogBinding.btnCancelTask.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSaveTask.setOnClickListener {
            val title = dialogBinding.etTaskTitle.text?.toString()?.trim() ?: ""
            val description = dialogBinding.etTaskDescription.text?.toString()?.trim() ?: ""

            if (title.isEmpty()) {
                dialogBinding.tilTaskTitle.error = "Task title is required"
                return@setOnClickListener
            }
            if (title.length > 100) {
                dialogBinding.tilTaskTitle.error = "Title cannot exceed 100 characters"
                return@setOnClickListener
            }
            if (description.length > 500) {
                dialogBinding.tilTaskDescription.error = "Description cannot exceed 500 characters"
                return@setOnClickListener
            }

            dialogBinding.tilTaskTitle.error = null
            dialogBinding.tilTaskDescription.error = null

            val category = when (dialogBinding.rgCategory.checkedRadioButtonId) {
                R.id.rbMerchandising -> "MERCHANDISING"
                R.id.rbAudit -> "AUDIT"
                else -> "INVENTORY"
            }

            dialogBinding.btnSaveTask.isEnabled = false

            if (isEditing) {
                viewModel.updateTask(existingTask, title, description, category) { success, errorMsg ->
                    if (_binding == null) return@updateTask
                    dialogBinding.btnSaveTask.isEnabled = true
                    if (success) {
                        Snackbar.make(binding.root, "Task updated successfully", Snackbar.LENGTH_SHORT)
                            .setAnchorView(binding.fabAddTask)
                            .show()
                        dialog.dismiss()
                    } else {
                        Snackbar.make(binding.root, errorMsg ?: "Failed to update task", Snackbar.LENGTH_LONG).show()
                    }
                }
            } else {
                viewModel.saveTask(title, description, category) { success, errorMsg ->
                    if (_binding == null) return@saveTask
                    dialogBinding.btnSaveTask.isEnabled = true
                    if (success) {
                        Snackbar.make(binding.root, "Task created successfully", Snackbar.LENGTH_SHORT)
                            .setAnchorView(binding.fabAddTask)
                            .show()
                        dialog.dismiss()
                    } else {
                        Snackbar.make(binding.root, errorMsg ?: "Failed to create task", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        updateUi(state)
                    }
                }
                launch {
                    viewModel.taskCompletedEvent.collect { event ->
                        completionCelebrationMutex.withLock {
                            val root = _binding?.root as? ViewGroup ?: return@withLock
                            while (root.getChildAt(root.childCount - 1) is com.example.storevisitmanagement.ui.util.ConfettiView) {
                                delay(16)
                                if (_binding?.root !== root) return@withLock
                            }
                            if (viewModel.isLatestCompletionAction(event) &&
                                handledCompletionActionByTask[event.taskId] != event.actionId
                            ) {
                                handledCompletionActionByTask[event.taskId] = event.actionId
                                com.example.storevisitmanagement.ui.util.ConfettiView.show(root)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateUi(state: TaskListUiState) {
        latestTaskListState = state
        renderTaskListState(state)
    }

    private fun renderTaskListState(state: TaskListUiState) {
        val stateVersion = ++emptyStateGeneration
        binding.layoutEmpty.visibility = View.GONE

        when (state) {
            is TaskListUiState.Loading -> {
                binding.rvTasks.visibility = View.GONE
            }
            is TaskListUiState.Success -> {
                binding.rvTasks.visibility = View.VISIBLE
                submitTaskRows(state.tasks)
            }
            is TaskListUiState.Empty -> {
                val heldRows = taskAdapter.currentList.filter { it.id in pendingTaskDeletionIds }
                if (heldRows.isNotEmpty()) {
                    binding.rvTasks.visibility = View.VISIBLE
                    submitTaskRows(emptyList())
                } else {
                    binding.rvTasks.visibility = View.VISIBLE
                    submitTaskRows(emptyList()) {
                        binding.rvTasks.doOnPreDraw {
                            val showEmpty = {
                                val stillEmpty = _binding != null &&
                                    emptyStateGeneration == stateVersion &&
                                    latestTaskListState is TaskListUiState.Empty &&
                                    taskAdapter.currentList.isEmpty()
                                if (stillEmpty) {
                                    binding.rvTasks.visibility = View.GONE
                                    binding.layoutEmpty.visibility = View.VISIBLE
                                }
                            }
                            val animator = binding.rvTasks.itemAnimator
                            if (animator == null) showEmpty()
                            else animator.isRunning { showEmpty() }
                        }
                    }
                }
            }
            is TaskListUiState.Error -> {
                binding.rvTasks.visibility = View.GONE
                Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.fabAddTask)
                    .show()
            }
        }
    }

    private fun submitTaskRows(tasks: List<TaskEntity>, onCommitted: (() -> Unit)? = null) {
        val rowsToShow = tasks.toMutableList()
        taskAdapter.currentList.forEachIndexed { index, current ->
            if (current.id in pendingTaskDeletionIds && rowsToShow.none { it.id == current.id }) {
                rowsToShow.add(index.coerceAtMost(rowsToShow.size), current)
            }
        }

        successfulTaskDeletionIds.toList().forEach { taskId ->
            val rowIsInCurrentList = taskAdapter.currentList.any { it.id == taskId }
            val rowIsInNewList = rowsToShow.any { it.id == taskId }
            if (rowIsInCurrentList && !rowIsInNewList) {
                taskItemAnimator.markSuccessfulTaskDeletion(taskId)
                successfulTaskDeletionIds.remove(taskId)
            } else if (!rowIsInCurrentList && !rowIsInNewList) {
                successfulTaskDeletionIds.remove(taskId)
            }
        }
        taskAdapter.submitList(rowsToShow, onCommitted)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
