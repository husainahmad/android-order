# android-order

Harmoni POS Android is the landscape tablet checkout client for the Harmoni POS platform. It is a native Android app (single `MainActivity` hosting a Compose `NavHost`) that talks to the gateway at `http://<host>:<port>/api/v1/**`; it does not connect to any database directly.

The default server is `http://10.0.2.2:8080/` (Android emulator alias for the host machine and the gateway's default port). On a physical tablet, set the server host/port in **Settings**.

## What it does

- **Login and session handling**: username/password login via `/api/v1/auth/login`, encrypted token storage, single-flight refresh via `/api/v1/auth/refresh-token`, and one throttled 401/403 dialog that clears credentials and returns to login.
- **Catalogue browsing**: tier-scoped categories, products by category with keyset paging, product images, SKU selection and product customizations.
- **Multi-order checkout**: several concurrent order tabs, each with its own cart, customer, discount, remark, order type and idempotency key.
- **Customer lookup**: search and create customers through the customer service; walk-in sales remain unlinked.
- **Order lifecycle**: confirm `POST /api/v1/order` with `Idempotency-Key`, pay `PUT /api/v1/order`, void `PUT /api/v1/order/{id}/void`, and browse paged/filterable order history.
- **Payments and printing**: cash, QR and card payment selection, receipt/settlement printing to network, Bluetooth or USB printers.
- **Reports**: settlement, sales, daily and order-volume dialogs backed by `/api/v1/reports/**`.
- **Settings**: server host/port, HTTP vs HTTPS, printer type and address, device address, app language (English, Indonesian or system) and logout.

The device address is entered manually and stored in `device_prefs`; it can be set by double-tapping the logo on the sign-in screen or from **Settings**. After credentials and user profile load successfully, sign-in calls `GET /api/v1/devices/configuration?address=...`; sign-in is rejected if the address is missing or not registered, and tokens are cleared on validation failure.

## Tech stack

- Kotlin app sources (plus Java unit tests) targeting Java 17; Android Gradle Plugin 8.5.0 (build with JDK 17).
- `compileSdk` / `targetSdk` 34, `minSdk` 26, landscape, edge-to-edge UI.
- Gradle Kotlin DSL: root `build.gradle.kts`, `app/build.gradle.kts`, version catalog in `gradle/libs.versions.toml`.
- Jetpack Compose (Material 3) UI with an MVVM presentation layer.
- AndroidX AppCompat, Navigation Compose, Lifecycle ViewModel/StateFlow and Coil for image loading.
- Hilt dependency injection, Kotlin coroutines/StateFlow and repositories.
- Retrofit 2.9 + Gson + OkHttp 4.12 for transport; AndroidX Security Crypto for token storage.

## Code layout

```text
app/src/main/java/com/harmoni/pos/order/
├── PosApplication.kt                # initialises Token/Config/Printer managers
├── MainActivity.kt                  # host activity, Bluetooth permission + Compose root
├── LocalizedActivity.kt             # in-app English/Indonesian locale handling
├── data/model/                      # API request/response and cart models
├── data/remote/                     # ApiClient, ConfigManager, TokenManager, SessionManager,
│                                    # AuthService, MenuService, OrderService, CustomerService
├── data/repository/                 # Menu, Auth, Device and Order repositories,
│                                    # ApiErrorMapper and ApiException
├── domain/error/                    # AppError sealed model
├── di/                              # Hilt network and repository modules
├── ui/theme/                        # Compose Material 3 theme
├── ui/designsystem/                 # shared Material 3 components, including the
│                                    # global snackbar/dialog host and inline/full-screen errors
├── ui/error/                        # AppErrorHandler, effects and dialog state
├── ui/ComposeRoot.kt                # edge-to-edge Compose root installed by MainActivity
├── ui/AppNavHost.kt                 # Compose navigation, session dialog, back handling
├── ui/AppViewModel.kt               # activity-scoped navigation/session events
├── ui/common/                       # Compose device address dialog
├── ui/login/                        # LoginScreen, LoginViewModel, UnsupportedDeviceModeScreen
├── ui/orderpager/                   # Compose tab shell + HorizontalPager for the order tabs
├── ui/orderform/                    # Compose catalogue, cart, product/customer/preview/confirm dialogs
├── ui/orders/                       # Compose order list, filters and settlement dialog
├── ui/orderdetail/                  # Compose order detail dialog
├── ui/payment/                      # Compose payment dialog + PaymentViewModel
├── ui/reports/                      # Compose daily/sales report dialogs
├── ui/settings/                     # Compose settings dialog + SettingsViewModel
├── print/PrinterManager.kt          # network/Bluetooth/USB printing
└── util/                            # currency, time, receipts, language, cache helpers
```

Navigation starts on the `login` Compose destination: `QUICK_ORDER` moves to `order_pager`, `TABLE_ORDER` moves to the table-selection flow, and other modes are routed to `unsupported_mode`. The order workspace (Orders tab plus one tab per open order) is rendered entirely in Compose by `ui/orderpager/OrderPagerScreen.kt`.

## Error handling

Failures flow through one path:

```text
Retrofit/OkHttp -> ApiException -> ApiErrorMapper -> AppError -> ViewModel/UiState
                                                               -> AppErrorHandler -> Compose UI
```

`ApiErrorMapper` maps HTTP status, network I/O/timeouts and unknown exceptions to
the `AppError` sealed model (validation, business, auth, not found, conflict,
server, unavailable, network, unknown). 4xx server messages are shown when they
are safe; 5xx/transport details stay in the technical log (`AppErrorLogger`).

`AppErrorHandler` owns the single global dialog state and a `SharedFlow` of
snackbar effects, with a short de-duplication window. `AppErrorHost` (installed
in `ComposeRoot`) collects them lifecycle-aware and renders `PosErrorSnackbarHost`,
`PosErrorDialog`, or the screen-level `PosInlineError` / `PosFullScreenError`.
Existing screens keep their inline `PosErrorBanner` for screen-local errors,
which now auto-dismiss. 401 is still owned by `SessionManager`/`ApiClient`
(throttled login redirect); 403 is reported as a permission error. Payment
failures use the global dialog and never auto-retry; uncertain timeouts tell the
cashier to verify the transaction before trying again.

## Backend contract

All Retrofit services are created by `ApiClient` and share one base URL from `ConfigManager`. Menu/order/auth responses use the `RestAPIResponse` envelope (`data` is unwrapped by the models); customer endpoints return the resource directly.

| Service | Source | Endpoints |
| --- | --- | --- |
| Auth | `data/remote/AuthService.kt`, `TokenManager.kt` | `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh-token` |
| Menu | `data/remote/MenuService.kt` | `GET /api/v1/category/tier`, `GET /api/v1/product/category/{id}/price[/page]`, `GET /api/v1/product/{id}/customization`, `GET /api/v1/user/{username}`, `GET /api/v1/devices/configuration?address={address}` |
| Table | `data/remote/TableService.kt` | `GET /api/v1/floor/store/{storeId}`, `GET /api/v1/table/store/{storeId}`, `GET /api/v1/table/{id}`, `POST /api/v1/table/{id}/status`, `PUT /api/v1/table/layout` |
| Order | `data/remote/OrderService.kt` | `GET /api/v1/order[/page]`, `POST /api/v1/order`, `PUT /api/v1/order`, `PUT /api/v1/order/{id}/void`, `GET /api/v1/reports/{settlement,sales,daily,order-volume}` |
| Table merge | `data/remote/OrderService.kt` | `POST /api/v1/order/table/merge`, `POST /api/v1/order/table/unmerge`, `GET /api/v1/order/table/merges` |
| Customer | `data/remote/CustomerService.kt` | `GET /api/v1/customers`, `POST /api/v1/customers` |

`Authorization: Bearer <accessToken>` is added to every non-auth request. Auth endpoints are excluded from the token interceptor and from session-expiry logout handling.

The device configuration response returns the mode-specific fields plus `deviceMode`. The app routes `QUICK_ORDER` devices to the order workspace and `TABLE_ORDER` devices to the table-selection flow; `CASHIER_POS` and `SELF_ORDER_KIOSK` are blocked with an unsupported-mode screen. When `deviceMode` is absent, the app infers it from the configuration shape for backward compatibility.

## Local state

| Store | Purpose |
| --- | --- |
| `server_prefs` | gateway host, port and `useHttps`; changing it resets cached Retrofit clients |
| `pos_secure_prefs` | encrypted access/refresh tokens and cached user/store/chain/brand profile; falls back to `pos_prefs` when the device keystore is unavailable |
| `printer_prefs` | selected printer type, network address/port, Bluetooth MAC or USB device name |
| `device_prefs` | manually entered unique device address and validated device mode, verified against the menu service after login |
| `perm_prefs` | remembers that Bluetooth permission was already requested |
| `JsonCache` | cache files under the app cache dir for categories and products |

## Setup

1. Install Android Studio with Android SDK 34 and a JDK suitable for AGP 8.5 (JDK 17 recommended).
2. Keep `local.properties` pointing at your local SDK path; do not commit machine-specific paths or secrets.
3. Emulator: leave the default host `10.0.2.2` and port `8080`. Physical device: open **Settings** and enter the gateway's LAN IP/host and port.
4. Cleartext HTTP is disabled by default. The debug allowlist in `app/src/main/res/xml/network_security_config.xml` currently covers `10.0.2.2`, `localhost` and `103.150.197.7`. Add any other HTTP dev host there, or enable HTTPS with a trusted certificate.
5. Bluetooth printing on Android 12+ requires **Nearby devices** (`BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN`). Android 8–11 uses legacy Bluetooth permissions and may show no runtime prompt; this is expected.

## Build and test

Run from this directory:

```bash
./gradlew assembleDebug
./gradlew installDebug
./gradlew test
./gradlew connectedAndroidTest
./gradlew lint
```

Unit tests are under `app/src/test/java`; the single Espresso smoke test is under `app/src/androidTest/java`.

## Gotchas

- `ApiClient` caches one OkHttpClient and one Retrofit per service; `ConfigManager.save()` or logout resets them.
- A 401 triggers one refresh attempt via `TokenAuthenticator`; a final 401 or any 403 clears credentials and posts a throttled event to `SessionManager`.
- Each order tab owns its idempotency key, rotated after a successful confirm so retries never reuse a completed key.
- The header's "printer ready" indicator currently means a printer address is configured, not that the printer link was verified.
- `PosApplication.getAppContext()` is deprecated; prefer passing an `Activity`/`Context` or `context.getApplicationContext()`.
- The app relies on backend report scoping; it does not send explicit `storeIds` to `/api/v1/reports/**`.
