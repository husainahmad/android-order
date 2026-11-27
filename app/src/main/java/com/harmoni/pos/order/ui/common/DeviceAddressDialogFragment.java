package com.harmoni.pos.order.ui.common;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.harmoni.pos.order.R;
import com.harmoni.pos.order.data.remote.DeviceAddressManager;
import com.harmoni.pos.order.data.remote.DeviceModeManager;
import com.harmoni.pos.order.databinding.DialogDeviceAddressBinding;

public class DeviceAddressDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY = "device_address";

    private DialogDeviceAddressBinding binding;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setCancelable(true);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogDeviceAddressBinding.inflate(inflater, container, false);
        return com.harmoni.pos.order.util.DialogFrame.wrap(inflater.getContext(), binding.getRoot());
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String address = DeviceAddressManager.get();
        binding.deviceAddressInput.setText(address);
        binding.deviceAddressInput.setSelection(address.length());
        binding.deviceSaveButton.setEnabled(!address.isEmpty());

        binding.deviceAddressInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.deviceAddressLayout.setError(null);
                binding.deviceSaveButton.setEnabled(!s.toString().trim().isEmpty());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.deviceAddressInput.setOnEditorActionListener((v, actionId, event) -> {
            saveAddress();
            return true;
        });

        binding.deviceSaveButton.setOnClickListener(v -> saveAddress());
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() == null || getDialog().getWindow() == null) return;
        getDialog().setCanceledOnTouchOutside(true);
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        float density = getResources().getDisplayMetrics().density;
        int width = Math.min((int) (screenWidth * 0.82f), (int) (560 * density));
        getDialog().getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        com.harmoni.pos.order.util.DialogFrame.dimBehind(getDialog().getWindow(), 0.35f);
    }

    private void saveAddress() {
        Editable text = binding.deviceAddressInput.getText();
        String address = text == null ? "" : text.toString().trim();
        if (address.isEmpty()) {
            binding.deviceAddressLayout.setError(getString(R.string.device_address_required));
            return;
        }
        DeviceAddressManager.save(address);
        DeviceModeManager.clear();
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, new Bundle());
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
