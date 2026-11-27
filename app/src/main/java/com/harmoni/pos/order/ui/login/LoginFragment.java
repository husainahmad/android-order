package com.harmoni.pos.order.ui.login;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.harmoni.pos.order.R;
import com.harmoni.pos.order.ui.common.DeviceAddressDialogFragment;
import com.harmoni.pos.order.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private static final long DOUBLE_CLICK_MS = 350L;

    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;
    private long lastLogoTapAt;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        MaterialButton loginButton = binding.loginButton;
        TextInputEditText usernameInput = binding.usernameInput;
        TextInputEditText passwordInput = binding.passwordInput;
        ProgressBar progressBar = binding.progressBar;
        TextView errorText = binding.errorText;

        binding.loginCard.startAnimation(
                AnimationUtils.loadAnimation(requireContext(), R.anim.login_card_in));

        binding.loginLogo.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (now - lastLogoTapAt <= DOUBLE_CLICK_MS) {
                lastLogoTapAt = 0L;
                new DeviceAddressDialogFragment()
                        .show(getParentFragmentManager(), "device_address");
            } else {
                lastLogoTapAt = now;
            }
        });

        loginButton.setOnClickListener(v ->
                viewModel.login(usernameInput.getText().toString(), passwordInput.getText().toString()));

        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            viewModel.login(usernameInput.getText().toString(), passwordInput.getText().toString());
            return true;
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            loginButton.setEnabled(!loading);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message == null || message.isEmpty()) {
                errorText.setVisibility(View.GONE);
            } else {
                errorText.setText(message);
                errorText.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getNeedsDeviceAddress().observe(getViewLifecycleOwner(), needsAddress -> {
            if (Boolean.TRUE.equals(needsAddress)) {
                viewModel.consumeDeviceAddressRequest();
                new DeviceAddressDialogFragment()
                        .show(getParentFragmentManager(), "device_address");
            }
        });

        viewModel.getLoggedIn().observe(getViewLifecycleOwner(), loggedIn -> {
            if (Boolean.TRUE.equals(loggedIn)) {
                NavController navController = Navigation.findNavController(requireView());
                navController.navigate(R.id.action_login_to_orders);
            }
        });

        viewModel.getUnsupportedMode().observe(getViewLifecycleOwner(), mode -> {
            if (mode != null && !mode.isEmpty()) {
                viewModel.consumeUnsupportedMode();
                Bundle args = new Bundle();
                args.putString(UnsupportedDeviceModeFragment.ARG_MODE, mode);
                NavController navController = Navigation.findNavController(requireView());
                navController.navigate(R.id.action_login_to_unsupported_mode, args);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
