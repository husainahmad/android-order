package com.harmoni.pos.order.ui.login

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import com.harmoni.pos.order.ui.theme.LoginBrandText
import com.harmoni.pos.order.ui.theme.LoginBrandTextMuted
import com.harmoni.pos.order.ui.theme.LoginGradientCenter
import com.harmoni.pos.order.ui.theme.LoginGradientEnd
import com.harmoni.pos.order.ui.theme.LoginGradientStart
import kotlinx.coroutines.delay

@Composable
fun LoginRoute(
    viewModel: LoginViewModel,
    onLoggedIn: () -> Unit,
    onTableOrderMode: () -> Unit,
    onUnsupportedMode: (String) -> Unit,
    onNeedsDeviceAddress: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.error) {
        if (!state.error.isNullOrBlank()) {
            delay(4_000)
            viewModel.clearError()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.LoggedIn -> onLoggedIn()
                LoginEvent.TableOrderMode -> onTableOrderMode()
                is LoginEvent.UnsupportedMode -> onUnsupportedMode(event.mode)
                LoginEvent.NeedsDeviceAddress -> onNeedsDeviceAddress()
            }
        }
    }

    LoginScreen(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onLogin = viewModel::login,
        onLogoDoubleTap = onNeedsDeviceAddress,
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
    onLogoDoubleTap: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            BrandPanel(
                modifier = Modifier
                    .weight(if (wide) 0.42f else 0.32f)
                    .fillMaxHeight(),
                onLogoDoubleTap = onLogoDoubleTap,
            )
            Box(
                modifier = Modifier
                    .weight(if (wide) 0.58f else 0.68f)
                    .fillMaxHeight()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(animationSpec = tween(450)) +
                        slideInVertically(
                            animationSpec = tween(450),
                            initialOffsetY = { (it * 0.04f).toInt() },
                        ),
                ) {
                    SignInCard(
                        state = state,
                        onUsernameChange = onUsernameChange,
                        onPasswordChange = onPasswordChange,
                        onTogglePasswordVisibility = onTogglePasswordVisibility,
                        onLogin = onLogin,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandPanel(
    modifier: Modifier,
    onLogoDoubleTap: () -> Unit,
) {
    Column(
        modifier = modifier
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            LoginGradientStart,
                            LoginGradientCenter,
                            LoginGradientEnd,
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                )
            }
            .padding(start = 40.dp, top = 40.dp, end = 40.dp, bottom = 28.dp),
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary)
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onLogoDoubleTap() })
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo_cup),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(40.dp),
            )
        }

        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.padding(top = 24.dp),
            color = LoginBrandText,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            modifier = Modifier.padding(top = 4.dp),
            color = LoginBrandTextMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.login_brand_tagline),
            modifier = Modifier.padding(top = 28.dp),
            color = LoginBrandText,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        )

        Spacer(Modifier.weight(1f))

        FeatureRow(
            iconRes = R.drawable.ic_empty_cart,
            text = stringResource(R.string.login_feature_orders),
        )
        FeatureRow(
            iconRes = R.drawable.ic_printer,
            text = stringResource(R.string.login_feature_printing),
            modifier = Modifier.padding(top = 12.dp),
        )
        FeatureRow(
            iconRes = R.drawable.ic_report_daily,
            text = stringResource(R.string.login_feature_reports),
            modifier = Modifier.padding(top = 12.dp),
        )

        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.13f)),
        )
        Text(
            text = stringResource(R.string.login_brand_footer),
            modifier = Modifier.padding(top = 14.dp),
            color = LoginBrandTextMuted,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun FeatureRow(
    iconRes: Int,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.tertiary),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = LoginBrandTextMuted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SignInCard(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Card(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(32.dp)) {
            Text(
                text = stringResource(R.string.login_welcome),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.login_sign_in_subtitle),
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = state.username,
                onValueChange = onUsernameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                label = { Text(stringResource(R.string.hint_username)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
            )

            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                label = { Text(stringResource(R.string.hint_password)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (state.passwordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = null,
                        )
                    }
                },
                visualTransformation = if (state.passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onLogin() }),
            )

            state.error?.takeIf { it.isNotEmpty() }?.let { message ->
                Text(
                    text = message,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                )
            }

            Button(
                onClick = onLogin,
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.login),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(28.dp)
                        .align(Alignment.CenterHorizontally),
                    strokeWidth = 3.dp,
                )
            }

            Text(
                text = stringResource(R.string.login_help),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(name = "Login - tablet", showBackground = true, widthDp = 1280, heightDp = 800)
@Composable
private fun LoginScreenPreview() {
    KopiHarmoniTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(username = "cashier"),
            onUsernameChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLogin = {},
            onLogoDoubleTap = {},
        )
    }
}

@Preview(name = "Login - phone", showBackground = true, widthDp = 411, heightDp = 891)
@Composable
private fun LoginScreenPhonePreview() {
    KopiHarmoniTheme(darkTheme = false) {
        LoginScreen(
            state = LoginUiState(username = "cashier", error = "Invalid username or password"),
            onUsernameChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLogin = {},
            onLogoDoubleTap = {},
        )
    }
}
