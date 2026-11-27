package com.harmoni.pos.order.ui.login;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.harmoni.pos.order.PosApplication;
import com.harmoni.pos.order.R;
import com.harmoni.pos.order.data.model.ApiResponse;
import com.harmoni.pos.order.data.model.AuthResponse;
import com.harmoni.pos.order.data.model.DeviceConfiguration;
import com.harmoni.pos.order.data.model.User;
import com.harmoni.pos.order.data.remote.ApiClient;
import com.harmoni.pos.order.data.remote.DeviceAddressManager;
import com.harmoni.pos.order.data.remote.DeviceModeManager;
import com.harmoni.pos.order.data.remote.LoginRequest;
import com.harmoni.pos.order.data.remote.SessionManager;
import com.harmoni.pos.order.data.remote.TokenManager;
import com.harmoni.pos.order.util.JsonCache;

import java.io.IOException;
import java.lang.reflect.Type;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginViewModel extends AndroidViewModel {

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loggedIn = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> needsDeviceAddress = new MutableLiveData<>(false);
    private final MutableLiveData<String> unsupportedMode = new MutableLiveData<>();

    public LoginViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public LiveData<Boolean> getLoggedIn() {
        return loggedIn;
    }

    public LiveData<Boolean> getNeedsDeviceAddress() {
        return needsDeviceAddress;
    }

    public LiveData<String> getUnsupportedMode() {
        return unsupportedMode;
    }

    public void consumeDeviceAddressRequest() {
        needsDeviceAddress.setValue(false);
    }

    public void consumeUnsupportedMode() {
        unsupportedMode.setValue(null);
    }

    public void login(String username, String password) {
        if (username.trim().isEmpty() || password.isEmpty()) {
            error.setValue("Please enter username and password");
            return;
        }
        error.setValue("");
        needsDeviceAddress.setValue(false);
        unsupportedMode.setValue(null);
        loggedIn.setValue(false);
        loading.setValue(true);
        ApiClient.authService().login(new LoginRequest(username.trim(), password))
                .enqueue(new Callback<AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthResponse> call,
                                           @NonNull Response<AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && !response.body().getAccessToken().isEmpty()) {
                            AuthResponse auth = response.body();
                            TokenManager.setTokens(auth.getAccessToken(), auth.getRefreshToken());
                            SessionManager.resetThrottle();
                            fetchUser(username.trim());
                        } else {
                            loading.setValue(false);
                            error.setValue("Login failed: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<AuthResponse> call,
                                          @NonNull Throwable t) {
                        loading.setValue(false);
                        error.setValue("Network error: " + t.getMessage());
                    }
                });
    }

    private void fetchUser(String username) {
        ApiClient.menuService().getUser(username).enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<User>> call,
                                   @NonNull Response<ApiResponse<User>> response) {
                if (response.isSuccessful() && response.body() != null
                        && response.body().getData() != null) {
                    TokenManager.saveUser(response.body().getData());
                    validateDevice();
                } else {
                    loading.setValue(false);
                    if (response.code() == 401 || response.code() == 403) return;
                    error.setValue("Failed to load user: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                loading.setValue(false);
                error.setValue("Network error: " + t.getMessage());
            }
        });
    }

    private void validateDevice() {
        String address = DeviceAddressManager.get();
        if (address.isEmpty()) {
            rejectDeviceValidation(getApplication().getString(R.string.device_address_required_before_login), true);
            return;
        }
        ApiClient.menuService().deviceConfiguration(address)
                .enqueue(new Callback<ApiResponse<DeviceConfiguration>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<DeviceConfiguration>> call,
                                           @NonNull Response<ApiResponse<DeviceConfiguration>> response) {
                        if (response.isSuccessful()) {
                            DeviceConfiguration configuration = response.body() == null
                                    ? null : response.body().getData();
                            if (configuration == null) {
                                rejectDeviceValidation(
                                        getApplication().getString(R.string.device_validation_unknown), false);
                                return;
                            }
                            String mode = configuration.resolveMode();
                            if (DeviceConfiguration.MODE_QUICK_ORDER.equals(mode)) {
                                DeviceModeManager.save(mode);
                                JsonCache.clear(PosApplication.getAppContext());
                                error.setValue("");
                                loading.setValue(false);
                                loggedIn.setValue(true);
                                return;
                            }
                            rejectUnsupportedMode(mode);
                            return;
                        }
                        boolean prompt = response.code() == 400 || response.code() == 404;
                        rejectDeviceValidation(validationFailureMessage(response, null), prompt);
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<DeviceConfiguration>> call,
                                          @NonNull Throwable t) {
                        rejectDeviceValidation(validationFailureMessage(null, t), false);
                    }
                });
    }

    private void rejectDeviceValidation(String message, boolean promptForAddress) {
        TokenManager.clearTokens();
        DeviceModeManager.clear();
        loading.setValue(false);
        needsDeviceAddress.setValue(promptForAddress);
        error.setValue(message);
    }

    private void rejectUnsupportedMode(String mode) {
        TokenManager.clearTokens();
        DeviceModeManager.save(mode);
        loading.setValue(false);
        error.setValue("");
        String displayMode = mode == null || mode.isEmpty()
                ? getApplication().getString(R.string.device_mode_unknown) : mode;
        unsupportedMode.setValue(displayMode);
    }

    private String validationFailureMessage(Response<?> response, Throwable throwable) {
        String detail = "";
        if (response != null) {
            ResponseBody body = response.errorBody();
            if (body != null) {
                try {
                    String json = body.string();
                    Type type = new TypeToken<ApiResponse<Object>>() {}.getType();
                    ApiResponse<Object> apiError = new Gson().fromJson(json, type);
                    if (apiError != null && !apiError.getMessage().isEmpty()) {
                        detail = apiError.getMessage();
                    }
                } catch (IOException | RuntimeException ignored) {
                    detail = "";
                }
            }
            if (detail.isEmpty() && response.message() != null && !response.message().isEmpty()) {
                detail = response.message();
            }
            if (detail.isEmpty()) {
                detail = "HTTP " + response.code();
            }
        }
        if (detail.isEmpty() && throwable != null && throwable.getMessage() != null) {
            detail = throwable.getMessage();
        }
        if (detail.isEmpty()) {
            detail = getApplication().getString(R.string.device_validation_unknown);
        }
        return getApplication().getString(R.string.device_validation_failed, detail);
    }
}
