package com.harmoni.pos.order.ui.login;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.harmoni.pos.order.R;
import com.harmoni.pos.order.data.model.DeviceConfiguration;
import com.harmoni.pos.order.data.remote.DeviceAddressManager;
import com.harmoni.pos.order.databinding.FragmentUnsupportedModeBinding;
import com.harmoni.pos.order.ui.common.DeviceAddressDialogFragment;

public class UnsupportedDeviceModeFragment extends Fragment {

    public static final String ARG_MODE = "mode";

    private FragmentUnsupportedModeBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUnsupportedModeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String mode = getArguments() == null ? "" : getArguments().getString(ARG_MODE, "");
        String modeLabel = modeLabel(mode);
        binding.unsupportedModeMessage.setText(getString(R.string.unsupported_mode_message, modeLabel));
        binding.unsupportedModeCurrent.setText(
                getString(R.string.unsupported_mode_current_mode, modeLabel));
        binding.unsupportedModeAddress.setText(
                getString(R.string.unsupported_mode_address, DeviceAddressManager.get()));

        binding.changeDeviceAddressButton.setOnClickListener(v ->
                new DeviceAddressDialogFragment()
                        .show(getParentFragmentManager(), "device_address"));

        binding.backToSignInButton.setOnClickListener(v -> backToSignIn());

        getParentFragmentManager().setFragmentResultListener(
                DeviceAddressDialogFragment.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, result) -> backToSignIn());
    }

    private void backToSignIn() {
        if (!isAdded()) return;
        NavController navController = Navigation.findNavController(requireView());
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.nav_unsupported_mode) {
            navController.popBackStack();
        }
    }

    private String modeLabel(String mode) {
        if (mode == null || mode.isEmpty()) {
            return getString(R.string.device_mode_unknown);
        }
        switch (mode) {
            case DeviceConfiguration.MODE_CASHIER_POS:
                return getString(R.string.device_mode_cashier_pos);
            case DeviceConfiguration.MODE_TABLE_ORDER:
                return getString(R.string.device_mode_table_order);
            case DeviceConfiguration.MODE_SELF_ORDER_KIOSK:
                return getString(R.string.device_mode_self_order_kiosk);
            case DeviceConfiguration.MODE_QUICK_ORDER:
                return getString(R.string.device_mode_quick_order);
            default:
                return mode;
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
