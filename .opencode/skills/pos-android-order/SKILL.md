---
name: pos-android-order
description: Use when editing the POS Harmoni Android Kotlin/Java client, Jetpack Compose screens, order tabs, table-order flows, payment dialogs, Retrofit gateway clients, settings, printing, Gradle build, unit tests, or lint.
---

# POS Android Order

## Role

Native landscape Android tablet POS client. Single `MainActivity` hosts a Compose `NavHost`. It
talks only to the gateway at `http://<host>:<port>/api/v1/**` and has no local database.

Pair with `pos-platform` for backend contracts.

## Key areas

```text
app/src/main/java/com/harmoni/pos/order/
├── PosApplication.java / MainActivity.java / LocalizedActivity.java
├── data/model/          # API and cart models
├── data/remote/         # ApiClient, ConfigManager, TokenManager, services
├── data/repository/     # menu, auth, device, order repositories
├── di/                  # Hilt modules
├── ui/theme/            # Material 3 theme
├── ui/ComposeRoot.kt / AppNavHost.kt / AppViewModel.kt
├── ui/login/            # login + unsupported device mode
├── ui/orderpager/       # tab shell + HorizontalPager
├── ui/orderform/        # catalogue, cart, product/customer/preview/confirm dialogs
├── ui/orders/           # order list/filter/settlement
├── ui/orderdetail/
├── ui/payment/          # PaymentViewModel + payment dialog/panel
├── ui/reports/
├── ui/settings/
├── ui/tableselection/ + ui/tablebill/   # current table-order additions
├── print/PrinterManager.java
└── util/
```

## Build and test

Use JDK 17.

```bash
./gradlew assembleDebug
./gradlew installDebug
./gradlew test
./gradlew connectedAndroidTest
./gradlew lint
```

Unit tests: `app/src/test/java`. Espresso smoke test: `app/src/androidTest/java`.

## Invariants

- Gateway-only; no direct service/database access.
- No local database; API responses are the source of truth.
- Device mode is validated after login; inspect `AppNavHost` before changing mode routing.
- Each order tab owns its idempotency key and rotates it after an order-affecting edit.
- Payment ids: `1` cash, `2` QR, `3` card.
- Order statuses: `PENDING`, `CONFIRMED`, `PAID`, `VOID`.
- Do not hardcode tax/service-charge rates; use API totals.
- Use shared constants/resources for payment methods, statuses, table arguments, pagination, and
  settings defaults.
- Report scoping is backend-owned; do not send arbitrary store ids.

## Workflows

### Change a Compose screen

1. Keep MVVM boundaries: screen/composable → ViewModel → repository/service.
2. Use state flows and immutable UI state; avoid business logic in composables.
3. Reuse `ui/designsystem` and common components before creating equivalents.
4. Add string resources for user-facing text.
5. Verify landscape layout and dark/light themes.

### Change API or auth

1. Update Retrofit services and models under `data/remote`/`data/model`.
2. Preserve `Authorization: Bearer` behavior and auth endpoint exclusions.
3. Preserve single-flight refresh and session-expiry handling.
4. Reset cached Retrofit clients when server config changes.
5. Update the README backend contract table.

### Change payment/order/table flow

1. Trace ViewModel, repository, dialog, and backend request.
2. Keep payment ids/status constants centralized.
3. Validate cash before payment and keep split/full payment semantics.
4. For table-order changes, verify `TableSelection`, `OrderFromTable`, and `TableBill` contracts.
5. Add unit tests and run lint.

## Pitfalls

- Do not add a Room/local database for backend data.
- Do not hardcode API hosts, ports, rates, role/payment ids, or user-facing strings.
- Do not log tokens or customer PII.
- Do not duplicate payment/order logic across screens; use shared ViewModels/components.
- Do not assume the README covers every current mode; inspect navigation and device-mode config.
- Cleartext HTTP is debug-allowlisted; update network security config for new dev hosts or use TLS.

## Verification

- `./gradlew test lint`
- Build/install debug on an emulator or device.
- Login, device-mode validation, catalogue, multi-tab cart, confirm/pay/void, printing, reports.
- Exercise table-order flows if touched.
- Check session expiry/refresh and settings changes.
