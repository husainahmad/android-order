package com.harmoni.pos.order.ui.login

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.AuthResponse
import com.harmoni.pos.order.data.model.User
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.domain.repository.AuthRepository
import com.harmoni.pos.order.domain.repository.DeviceRepository
import com.harmoni.pos.order.domain.model.DeviceValidation
import com.harmoni.pos.order.ui.FakeDeviceStore
import com.harmoni.pos.order.ui.FakeMenuRepository
import com.harmoni.pos.order.ui.FakeTokenStore
import com.harmoni.pos.order.util.StringProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun emptyCredentialsShowsError() = runTest {
        val auth = FakeAuthRepository()
        val viewModel = newLoginViewModel(FakeStringProvider(), auth, FakeDeviceRepository())

        viewModel.login()
        advanceUntilIdle()

        assertEquals("Please enter username and password", viewModel.state.value.error)
        assertEquals(0, auth.loginCalls)
    }

    @Test
    fun successfulLoginEmitsLoggedIn() = runTest {
        val viewModel = newLoginViewModel(
            FakeStringProvider(),
            FakeAuthRepository(),
            FakeDeviceRepository(result = DeviceValidation.QuickOrder),
        )

        viewModel.onUsernameChange("cashier")
        viewModel.onPasswordChange("secret")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(LoginEvent.LoggedIn, viewModel.events.first())
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun invalidCredentialsShowsHttpError() = runTest {
        val viewModel = newLoginViewModel(
            FakeStringProvider(),
            FakeAuthRepository(
                loginResult = Result.failure(ApiException(401, "Unauthorized")),
            ),
            FakeDeviceRepository(),
        )

        viewModel.onUsernameChange("cashier")
        viewModel.onPasswordChange("wrong")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Unauthorized", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun unsupportedModeEmitsEvent() = runTest {
        val viewModel = newLoginViewModel(
            FakeStringProvider(),
            FakeAuthRepository(),
            FakeDeviceRepository(result = DeviceValidation.Unsupported("CASHIER_POS")),
        )

        viewModel.onUsernameChange("cashier")
        viewModel.onPasswordChange("secret")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(LoginEvent.UnsupportedMode("CASHIER_POS"), viewModel.events.first())
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun missingAddressEmitsPromptAndError() = runTest {
        val viewModel = newLoginViewModel(
            FakeStringProvider(),
            FakeAuthRepository(),
            FakeDeviceRepository(result = DeviceValidation.MissingAddress),
        )

        viewModel.onUsernameChange("cashier")
        viewModel.onPasswordChange("secret")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(LoginEvent.NeedsDeviceAddress, viewModel.events.first())
        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.error!!.isNotEmpty())
    }

    @Test
    fun deviceFailureShowsFormattedMessage() = runTest {
        val viewModel = newLoginViewModel(
            FakeStringProvider(),
            FakeAuthRepository(),
            FakeDeviceRepository(
                result = DeviceValidation.Failure(
                    httpCode = 404,
                    detail = "Unknown device",
                    promptForAddress = true,
                ),
            ),
        )

        viewModel.onUsernameChange("cashier")
        viewModel.onPasswordChange("secret")
        viewModel.login()
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.error!!.contains("Unknown device"))
        assertEquals(LoginEvent.NeedsDeviceAddress, viewModel.events.first())
    }

    private class FakeStringProvider : StringProvider {
        override fun get(id: Int, vararg args: Any): String =
            "string-$id" + args.joinToString(prefix = ":", separator = ",")
    }

    private class FakeAuthRepository(
        var loginResult: Result<AuthResponse> = Result.success(authResponse()),
        var userResult: Result<User> = Result.success(user()),
    ) : AuthRepository {

        var loginCalls = 0

        override suspend fun login(username: String, password: String): Result<AuthResponse> {
            loginCalls++
            return loginResult
        }

        override suspend fun fetchUser(username: String): Result<User> = userResult
    }

    private class FakeDeviceRepository(
        var result: DeviceValidation = DeviceValidation.QuickOrder,
    ) : DeviceRepository {
        override suspend fun validate(address: String): DeviceValidation = result
    }

    private companion object {
        fun authResponse(): AuthResponse = Gson().fromJson(
            """{"accessToken":"access","refreshToken":"refresh"}""",
            AuthResponse::class.java,
        )

        fun user(): User = Gson().fromJson(
            """{"id":1,"username":"cashier"}""",
            User::class.java,
        )
    }
}

private fun newLoginViewModel(
    strings: StringProvider,
    auth: AuthRepository,
    device: DeviceRepository,
): LoginViewModel = LoginViewModel(
    strings = strings,
    authRepository = auth,
    deviceRepository = device,
    menuRepository = FakeMenuRepository(),
    tokenStore = FakeTokenStore(),
    deviceStore = FakeDeviceStore(),
)
