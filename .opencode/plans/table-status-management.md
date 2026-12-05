# Table Status Management Implementation Plan

## Overview
Implement full table status lifecycle management for POS Harmoni, enabling cashiers to:
1. **Seat a table** — Change from Available → Occupied when guests arrive
2. **Mark ready for bill** — Change from Occupied → Bill requested when orders are complete
3. **Checkout reservation** — Change from Reserved → Occupied when guests check in
4. **Clear after payment** — Automatically set table to Available after all orders are paid

---

## Backend API Requirements

### New Endpoint: Update Table Status

**Location**: `POST /api/v1/table/{id}/status`

**Request Body**:
```json
{
  "status": "AVAILABLE|OCCUPIED|RESERVED|BILL_REQUESTED",
  "reason": "optional - cashier note for reservation checkout/seat"
}
```

**Response**: Updated `DiningTable` object (same schema as GET `/api/v1/table/{id}`)

**Implementation Notes**:
- Backend must validate status transitions (e.g., can't set RESERVED directly from AVAILABLE)
- Backend should update `openedAt` timestamp when changing to OCCUPIED or RESERVED
- Backend should clear `openedAt` when changing to AVAILABLE
- Backend should return 400 with error message for invalid transitions

---

## Frontend Architecture Changes

### 1. TableService (data/remote/TableService.java)

Add new interface method:
```java
@POST("api/v1/table/{id}/status")
Call<ApiResponse<DiningTable>> updateTableStatus(
    @Path("id") int tableId,
    @Body TableStatusRequest request
);
```

### 2. TableStatusRequest Model (data/model/TableStatusRequest.java)

```java
package com.harmoni.pos.order.data.model;

public class TableStatusRequest {
    private String status;
    private String reason;

    public TableStatusRequest(String status, String reason) {
        this.status = status;
        this.reason = reason;
    }

    // getters and setters
}
```

### 3. TableRepository (data/repository/TableRepository.kt)

Add new method:
```kotlin
suspend fun updateTableStatus(tableId: Int, status: String, reason: String?): Result<DiningTable>
```

Implementation delegates to `tableService.updateTableStatus`.

### 4. TableSelectionViewModel (ui/tableselection/TableSelectionViewModel.kt)

Add state for status operations:
```kotlin
data class TableSelectionUiState(
    // ... existing fields
    val isUpdatingStatus: Boolean = false
)

// Add methods
fun seatTable(tableId: Int) = updateTableStatus(tableId, DiningTable.STATUS_OCCUPIED, null)
fun markBillRequested(tableId: Int) = updateTableStatus(tableId, DiningTable.STATUS_BILL_REQUESTED, null)
fun checkoutReservation(tableId: Int, reason: String) = updateTableStatus(tableId, DiningTable.STATUS_OCCUPIED, reason)
fun clearTable(tableId: Int) = updateTableStatus(tableId, DiningTable.STATUS_AVAILABLE, null)
```

### 5. TableSelectionScreen (ui/tableselection/TableSelectionScreen.kt)

#### UI Components

**A. Status Action Buttons** (in SelectedTablePane, below the Customer row)

Add buttons based on current status:

```kotlin
when (table.status.uppercase()) {
    DiningTable.STATUS_AVAILABLE -> {
        // Seat button
        OutlinedButton(onClick = { viewModel.seatTable(table.id) }) {
            Text(stringResource(R.string.seat_table))
        }
    }
    DiningTable.STATUS_OCCUPIED -> {
        // Mark ready for bill button
        OutlinedButton(onClick = { viewModel.markBillRequested(table.id) }) {
            Text(stringResource(R.string.ready_for_bill))
        }
    }
    DiningTable.STATUS_BILL_REQUESTED -> {
        // Clear/Available button
        OutlinedButton(onClick = { viewModel.clearTable(table.id) }) {
            Text(stringResource(R.string.clear_table))
        }
    }
    DiningTable.STATUS_RESERVED -> {
        // Checkout reservation button
        OutlinedButton(onClick = { viewModel.checkoutReservation(table.id, table.openedAt) }) {
            Text(stringResource(R.string.checkout_reservation))
        }
    }
}
```

**B. Confirmation Dialog**

Before confirming status change, show a dialog:
- Seat: "Seat table {name}?" (no confirmation)
- Ready for bill: "Mark {name} as ready for bill?"
- Clear: "Clear {name} (make available)?"
- Checkout reservation: "Checkout reservation for {name} at {openedAt}?"

Use existing `AlertDialog` pattern from app.

**C. Loading States**

Disable buttons while `isUpdatingStatus` is true. Show `CircularProgressIndicator` in place of button text.

### 6. Payment Integration (TableBillViewModel)

After successful payment, check if all orders on the table are paid. If yes, automatically clear the table:

```kotlin
fun payOrders(paymentId: Int, orderIds: Set<Int> = emptySet()) {
    // ... existing payment logic

    onSuccess = { orders ->
        applyOrders(orders, transform = { state ->
            val allPaid = orders.all { order -> order.isPaid() }
            state.copy(
                submitting = false,
                paidEvent = if (allPaid) state.paidEvent + 1 else state.paidEvent,
            )
        })
    }
}
```

In `TableBillScreen`, after `paidEvent` updates, trigger table clear:

```kotlin
LaunchedEffect(state.paidEvent) {
    if (state.paidEvent > 0) {
        // Clear table after successful payment
        viewModel.clearTable()
    }
}
```

### 7. String Resources (res/values/strings.xml)

Add new strings:
```xml
<string name="seat_table">Seat table</string>
<string name="ready_for_bill">Ready for bill</string>
<string name="clear_table">Clear table</string>
<string name="checkout_reservation">Checkout reservation</string>
<string name="confirm_seat_table">Seat table %s?</string>
<string name="confirm_ready_for_bill">Mark %s as ready for bill?</string>
<string name="confirm_clear_table">Clear %s (make available)?</string>
<string name="confirm_checkout_reservation">Checkout reservation for %s at %s?</string>
<string name="table_status_update_failed">Failed to update table status: %s</string>
<string name="table_status_updated">Table status updated</string>
```

Corresponding Indonesian strings in `res/values-in/strings.xml`.

---

## Implementation Order

### Phase 1: Backend API (if server is under your control)
1. Implement `POST /api/v1/table/{id}/status` endpoint
2. Add status transition validation
3. Update `openedAt` timestamps appropriately
4. Test endpoint manually

### Phase 2: Data Layer (Android app)
1. Create `TableStatusRequest.java` model
2. Add `updateTableStatus` to `TableService.java`
3. Add `updateTableStatus` to `TableRepository.kt`
4. Add loading/error state to `TableSelectionViewModel`
5. Add status update methods to `TableSelectionViewModel`

### Phase 3: UI Components
1. Add new string resources
2. Update `TableSelectionScreen.kt` to show status action buttons
3. Add confirmation dialogs for each action
4. Add loading states and error handling
5. Add toast notifications for success/failure

### Phase 4: Payment Integration
1. Add table clear trigger in `TableBillViewModel`
2. Test automatic clearing after payment
3. Ensure table refresh happens after clearing

### Phase 5: Testing
1. Test each status transition manually
2. Test error cases (invalid transitions, network errors)
3. Test payment → clear flow
4. Test landscape vs portrait layouts
5. Test dark/light themes

---

## UX Considerations

### Button Visibility
- Only show relevant buttons based on current status
- Hide "Add Order" button when table is OCCUPIED or BILL_REQUESTED (user should use "View order and pay" or "Ready for bill")
- Show "Seat table" only when AVAILABLE

### Loading States
- Disable all status action buttons while updating
- Show loading spinner inside button text
- Prevent double-clicks

### Error Handling
- Show error toast if API call fails
- Revert UI to previous state on error
- Do not show success toast if operation failed

### User Feedback
- Toast: "Table status updated" on success
- Toast: "Failed to update table status: {error}" on failure
- Confirm dialogs before destructive actions (Clear, Checkout reservation)

---

## Migration Notes

### Existing Behavior
- Tables with `OCCUPIED` or `BILL_REQUESTED` status are treated as occupied
- `DiningTable.isOccupied()` returns true for both statuses
- No manual way to change status existed

### New Behavior
- Cashiers can manually change table status
- Automatic clearing after payment
- Explicit checkout for reservations
- All status transitions are tracked and logged by backend

---

## Testing Checklist

- [ ] Seat available table → becomes OCCUPIED
- [ ] Mark OCCUPIED as ready for bill → becomes BILL_REQUESTED
- [ ] Mark BILL_REQUESTED as clear → becomes AVAILABLE
- [ ] Checkout RESERVED → becomes OCCUPIED
- [ ] Pay all orders on table → table becomes AVAILABLE
- [ ] Error handling for invalid status transitions
- [ ] Network error handling
- [ ] Loading states and button disabled states
- [ ] Toast notifications
- [ ] Confirm dialogs appear for all actions
- [ ] Confirm dialogs can be cancelled
- [ ] Layout works in landscape and portrait
- [ ] Dark theme styling
- [ ] Indonesian translations

---

## Dependencies

No new dependencies required. Uses existing:
- Retrofit 2.9
- Material 3
- Hilt
- Coroutines/StateFlow

---

## Risk Mitigation

1. **Invalid status transitions**: Backend should reject and return clear error message
2. **Race conditions**: Backend should use table-level locks or optimistic concurrency
3. **Data inconsistency**: Refresh table data after each status update
4. **User errors**: Confirm dialogs prevent accidental status changes
