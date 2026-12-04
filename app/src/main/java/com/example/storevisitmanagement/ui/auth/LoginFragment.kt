package com.example.storevisitmanagement.ui.auth

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.storevisitmanagement.R
import com.example.storevisitmanagement.data.SessionManager
import com.example.storevisitmanagement.data.sync.SyncManager
import com.example.storevisitmanagement.databinding.FragmentLoginBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private var employeeIconTint: ColorStateList? = null
    private var passwordIconTint: ColorStateList? = null
    private var defaultCardStrokeColor: Int = 0
    private var errorStrokeAnimator: android.animation.ValueAnimator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        SessionManager.init(requireContext())
        if (SessionManager.isLoggedIn()) {
            SyncManager.enqueueSyncWork(requireContext())
            try {
                findNavController().navigate(R.id.action_loginFragment_to_storeListFragment)
            } catch (_: Exception) {}
            return
        }

        setupEntranceAnimations()
        setupInputFocusEffects()
        val normalIconTint = ColorStateList.valueOf(requireContext().getColor(R.color.text_secondary))
        employeeIconTint = normalIconTint
        passwordIconTint = normalIconTint
        defaultCardStrokeColor = requireContext().getColor(R.color.border_divider)
        setupInputErrorResetListeners()

        binding.btnSignIn.setOnClickListener { button ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                button.animate().cancel()
                button.scaleX = 0.96f
                button.scaleY = 0.96f
                button.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
            }

            val employeeId = binding.etEmployeeId.text?.toString()?.trim() ?: ""
            // Preserve exact password characters entered by user (do not trim passwords).
            val password = binding.etPassword.text?.toString() ?: ""

            clearCardError()
            val employeeError = if (employeeId.isEmpty()) getString(R.string.error_employee_id_empty) else null
            val passwordError = if (password.isEmpty()) getString(R.string.error_password_empty) else null
            setInputError(binding.tilEmployeeId, employeeIconTint, employeeError)
            setInputError(binding.tilPassword, passwordIconTint, passwordError)

            if (employeeError == null && passwordError == null) {
                viewModel.login(employeeId, password)
            }
        }

        observeViewModel()
    }

    private fun setupEntranceAnimations() {
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return
        val views = arrayOf<View>(binding.ivBrandIcon, binding.tvBrandName, binding.tvWelcomeHeading, binding.cardLoginContainer)
        views.forEachIndexed { index, v ->
            v.alpha = 0f
            v.translationY = 50f
            v.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setStartDelay((index * 80).toLong())
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
    }

    private fun setupInputFocusEffects() {
        val focusListener = View.OnFocusChangeListener { v, hasFocus ->
            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                val scale = if (hasFocus) 1.01f else 1f
                v.animate().scaleX(scale).scaleY(scale).setDuration(150).start()
            }
        }
        binding.etEmployeeId.onFocusChangeListener = focusListener
        binding.etPassword.onFocusChangeListener = focusListener
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            setLoading(false)
                        }
                        is AuthUiState.Loading -> {
                            setLoading(true)
                        }
                        is AuthUiState.Success -> {
                            setLoading(false)
                            resetLoginErrorStyles()
                            viewModel.resetState()
                            SyncManager.enqueueSyncWork(requireContext())
                            findNavController().navigate(R.id.action_loginFragment_to_storeListFragment)
                        }
                        is AuthUiState.Error -> {
                            setLoading(false)
                            if (isInvalidCredentialsError(state.message)) {
                                setInputError(binding.tilEmployeeId, employeeIconTint, state.message)
                                setInputError(binding.tilPassword, passwordIconTint, state.message)
                            } else {
                                resetInputErrors()
                                animateLoginCardError()
                            }
                            if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                                val shake = android.view.animation.AnimationUtils.loadAnimation(requireContext(), R.anim.shake)
                                binding.cardLoginContainer.startAnimation(shake)
                            }
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG)
                                .setAnchorView(binding.btnSignIn)
                                .show()
                        }
                    }
                }
            }
        }
    }

    private fun setupInputErrorResetListeners() {
        binding.etEmployeeId.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                setInputError(binding.tilEmployeeId, employeeIconTint, null)
                clearCardError()
            }
        })
        binding.etPassword.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                setInputError(binding.tilPassword, passwordIconTint, null)
                clearCardError()
            }
        })
    }

    private fun setInputError(
        input: com.google.android.material.textfield.TextInputLayout,
        normalIconTint: ColorStateList?,
        message: String?
    ) {
        input.error = message
        input.setStartIconTintList(
            if (message == null) normalIconTint
            else ColorStateList.valueOf(requireContext().getColor(R.color.error_red))
        )
    }

    private fun resetInputErrors() {
        setInputError(binding.tilEmployeeId, employeeIconTint, null)
        setInputError(binding.tilPassword, passwordIconTint, null)
    }

    private fun resetLoginErrorStyles() {
        resetInputErrors()
        clearCardError()
    }

    private fun isInvalidCredentialsError(message: String): Boolean =
        message.contains("invalid employee id or password", ignoreCase = true) ||
            message.contains("invalid credentials", ignoreCase = true)

    private fun animateLoginCardError() {
        val card = binding.cardLoginContainer
        val errorColor = requireContext().getColor(R.color.error_red)
        errorStrokeAnimator?.cancel()
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) {
            card.setStrokeColor(ColorStateList.valueOf(errorColor))
            return
        }

        errorStrokeAnimator = android.animation.ValueAnimator.ofArgb(defaultCardStrokeColor, errorColor).apply {
            duration = 280L
            addUpdateListener { animator ->
                if (_binding != null) card.setStrokeColor(ColorStateList.valueOf(animator.animatedValue as Int))
            }
            start()
        }
    }

    private fun clearCardError() {
        errorStrokeAnimator?.cancel()
        errorStrokeAnimator = null
        _binding?.cardLoginContainer?.let { card ->
            card.clearAnimation()
            card.setStrokeColor(ColorStateList.valueOf(defaultCardStrokeColor))
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnSignIn.isEnabled = !isLoading
        binding.etEmployeeId.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.btnSignIn.text = if (isLoading) "Signing in..." else getString(R.string.sign_in_button)
    }

    override fun onDestroyView() {
        errorStrokeAnimator?.cancel()
        errorStrokeAnimator = null
        super.onDestroyView()
        _binding = null
    }
}
