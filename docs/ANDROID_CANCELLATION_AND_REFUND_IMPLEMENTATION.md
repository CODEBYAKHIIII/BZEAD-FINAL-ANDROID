# BZEAD Android — Order Cancellation and Refund Implementation

**Document scope:** Android customer application and its Supabase cancellation/refund integration.  
**Last updated:** 12 December 2026  
**Repository:** `CODEBYAKHIIII/BZEAD-FINAL-ANDROID`

---

## 1. Purpose

This document describes the cancellation and refund workflow implemented for the BZEAD Android app.

The implementation enforces the customer cancellation cutoff, creates a refund request after an eligible paid order is cancelled, and displays the refund's recorded processing state in the Android order details screen.

The website's cancellation RPC, website frontend, Stripe checkout, and existing web payment configuration were not changed as part of this Android implementation.

## 2. Business rules

### Cancellation

- A customer can request cancellation only while the order is in one of these statuses: `pending`, `new`, `processing`, or `accepted`.
- Cancellation is rejected if an admin shipping-label path or manifest path has already been recorded.
- Cancellation is rejected if a Shiprocket or Shippo shipment record already exists for the order.
- Orders outside the permitted statuses cannot be cancelled through this Android customer flow.
- After packing, customers may refuse delivery if the parcel appears tampered with. This is delivery refusal guidance, not an additional cancellation action.

### Refund

- A refund request is created automatically when cancellation succeeds and the order has a positive total with payment status `paid`, `completed`, or `succeeded`.
- Orders that are unpaid, have a zero total, or do not have one of those successful payment statuses are cancelled without creating a refund request.
- The request is initially recorded as `requested` and must be reviewed by an administrator.
- Approval does not itself prove that money has reached the customer's account. The payment provider's recorded refund result must be updated and then shown to the customer.
- The Android UI communicates BZEAD's target of crediting the original payment method within 48 hours. This is a customer-facing target, not a technically guaranteed bank/provider settlement time.

## 3. Customer journey

```text
Customer opens an eligible order
          |
          v
Selects Cancel Order and a reason
          |
          v
Android calls cancel_order_before_packing_by_user
          |
          +---- Rejected --> Show server error; order remains unchanged
          |
          v
Server validates ownership, status and packing/shipping markers
          |
          v
Order status becomes cancelled
          |
          +---- Paid order --> Create refund_requests row (requested)
          |
          +---- Not paid --> No refund request is created
          |
          v
Android displays cancelled order
          |
          v
Order Details loads the customer's refund_requests row
          |
          v
Refund Status card displays current recorded state
          |
          v
Admin reviews request and initiates the refund using the
existing administrator refund process
          |
          v
Refund provider result is saved to refund_requests
          |
          v
Android displays the updated refund state on refresh/reopen
```

## 4. Android application implementation

### 4.1 API layer

**File:** `app/src/main/java/com/bzead/india/data/UserDataApi.kt`

The API layer contains:

- `cancelBuyerOrder(token, orderId, reason)`
  - Calls the Android-specific RPC endpoint:
    `POST rpc/cancel_order_before_packing_by_user`
  - Sends `p_order_id` and `p_reason`.
  - Treats the operation as successful only when the RPC response contains `success: true`.
  - Returns the server's error message when cancellation is rejected.
- `fetchBuyerRefundStatus(token, orderId)`
  - Reads the latest refund request for the order from `refund_requests`.
  - Selects the refund reference, amount, currency, request status, gateway status, request time, review time and paid time.
  - Returns a `BuyerRefundStatus` model for the UI.

The customer read is protected by the existing `refund_requests buyer read own` row-level security policy. That policy allows a buyer to read their own request and administrators to read requests as permitted by their role.

### 4.2 Repository layer

**File:** `app/src/main/java/com/bzead/india/data/BzeadRepository.kt`

The repository:

- Exposes `fetchBuyerRefundStatus(orderId)` to the UI.
- Calls the API using the current authenticated session token.
- Calls the cancellation API when the customer confirms cancellation.
- On successful cancellation, updates the local order state to `CANCELLED`, creates the existing customer order-cancelled notification, and reloads notifications.

The repository does not issue a payment-provider refund itself.

### 4.3 Order Details screen

**File:** `app/src/main/java/com/bzead/india/ui/screens/OrderDetailScreen.kt`

When an order details page loads, the screen refreshes the order and loads tracking events, return records, order status history and the latest refund status.

For a cancelled order with a refund request, it displays a **Refund Status** card containing:

- Refund reference number
- Refund amount and currency
- Original payment method label
- Current customer-facing refund state
- Explanatory message, including the 48-hour target

The current UI mapping is:

| Stored refund state | Gateway state | Customer-facing display |
|---|---|---|
| `requested` | Any/empty | Refund Processing; awaiting admin approval |
| `accepted` | Not completed | Refund Processing; approved and being processed |
| `paid` | `succeeded`, `processed`, or `completed` | Refund Completed |
| Other/non-completed | `failed` | Refund Processing Failed |
| `rejected` | Any | Refund Request Rejected |

The UI reads the saved gateway state. It does not independently query Razorpay or Stripe for live transaction status. The latest state appears after the order details are loaded again.

### 4.4 Orders list and cancellation availability

**File:** `app/src/main/java/com/bzead/india/ui/screens/OrdersScreen.kt`

The orders list includes cancellation availability guidance for later order states. The Order Details screen also disables cancellation for packed/shipped/in-transit/out-for-delivery states and shows the delivery-refusal guidance.

The server-side RPC remains the final authority. Hiding or disabling a button in the app is not treated as a security control.

## 5. Supabase implementation

### 5.1 Android-specific cancellation RPC

**Function:** `public.cancel_order_before_packing_by_user(uuid, text)`

**Migration files:**

- `supabase/migrations/20261212132000_android_cancel_orders_before_packing.sql`
- `supabase/migrations/20261212141000_android_cancellation_creates_refund_request.sql`

The second migration replaces the first function definition with the refund-request creation logic. Both migration files are retained in repository history; the later migration is the final deployed definition.

The function:

1. Requires an authenticated user.
2. Requires a non-empty cancellation reason.
3. Locks the order row while validating and updating it.
4. Checks that the order belongs to the authenticated customer.
5. Allows only `pending`, `new`, `processing`, and `accepted`.
6. Rejects orders with a generated admin label or manifest path.
7. Rejects orders with an existing Shiprocket or Shippo shipment record.
8. Updates the order to `cancelled` and records the reason, cancellation time and cancelling user.
9. For an eligible paid order, creates a refund request if one does not already exist for that order.
10. Writes an order cancellation record and an order status-history record.
11. Returns a JSON result including cancellation outcome and refund reference/amount where applicable.

The function is `SECURITY DEFINER` with `search_path` restricted to `public`. Execute permission is granted to `authenticated`; execution is revoked from `public` and `anon`.

### 5.2 Refund request record

The function creates a row in `public.refund_requests` with:

| Column | Value/source |
|---|---|
| `refund_number` | Generated refund reference (`REF-...`) |
| `order_id` | Cancelled order |
| `user_id` | Authenticated order owner |
| `amount` | Order total |
| `currency` | Order currency; defaults to INR if absent |
| `reason` | Customer cancellation reason |
| `status` | Initially `requested` |

If a refund request already exists for the order, the function reuses its ID/reference rather than inserting another request.

### 5.3 Administrator review and payout functions

The following existing database functions were inspected and are used by the existing administrator refund workflow:

- `admin_review_refund_request(p_request_id, p_decision, p_admin_note)`
  - Admin-only.
  - Accepts `accepted` or `rejected`.
  - Reviews only requests currently in `requested`.
  - Records reviewer and review timestamp.
- `admin_get_refund_payout_context(p_request_id)`
  - Admin-only.
  - Returns the refund request, order ID, payment intent ID, amount, currency and current status.
- `admin_mark_refund_paid(p_request_id, p_stripe_refund_id, p_stripe_refund_status)`
  - Admin-only.
  - Saves the provider refund ID/status and paid timestamp.
  - Sets the request to `failed` when the provider status is `failed` or `canceled`; otherwise sets it to `paid`.
  - Only updates requests in `accepted` or `failed`.

The existing `refund-payment` Edge Function is an administrator-triggered payout workflow, not an automatic refund triggered by customer cancellation. Its Razorpay refund helper has an INR limitation; do not assume that every international currency can be refunded through that helper.

## 6. Android backend separation and website isolation

### 6.1 Separate Android backend entry points

The Android application has its own backend-facing implementation for the relevant mobile flows. The Android app must call these Android-specific endpoints rather than reusing or changing the website's payment/cancellation endpoints.

| Android responsibility | Android-specific implementation |
|---|---|
| Cancel an order before packing | Supabase RPC: `public.cancel_order_before_packing_by_user(uuid, text)` |
| Create a Razorpay payment order | Edge Function: `android-razorpay-create-order` |
| Verify an Android Razorpay payment | Edge Function: `android-razorpay-verify-payment` |
| Configure the Android Razorpay function routes | Android repository: `supabase/config.toml`, with separate `[functions.android-razorpay-create-order]` and `[functions.android-razorpay-verify-payment]` entries |
| Android cancellation/refund API calls | Android app API/repository files described in Section 4 |

The Android Razorpay Edge Function source is maintained separately under:

- `supabase/functions/android-razorpay-create-order/index.ts`
- `supabase/functions/android-razorpay-verify-payment/index.ts`

These are separate Android function names and code paths. They are not replacements for the website's existing Razorpay functions. The Android cancellation RPC is also a separate function from the website's existing cancellation RPC.

### 6.2 What is separate, and what is shared

**Separate Android implementation:**
- Android app API calls and repository integration.
- Android cancellation RPC entry point.
- Android Razorpay create-order and payment-verification Edge Functions.
- Android-specific Edge Function configuration entries in this repository.
- Android UI and customer-facing order/refund status presentation.

**Shared backend infrastructure:**
- The Android and website deployments currently use the same Supabase project/database. This is separation at the application endpoint/function level, not a second independent Supabase project or database.
- Core order records and related order data remain in the shared database.
- The `public.refund_requests` table is shared.
- The existing administrator refund review and payout functions are shared.
- The existing `refund-payment` Edge Function is the shared administrator-triggered refund payout workflow; it is not an Android-only payout function.

Therefore, the accurate description is: **Android has its own payment and cancellation backend entry points, while selected database records and administrator refund infrastructure remain shared.** Do not describe the entire backend, database, or refund system as fully independent.

### 6.3 Website protection boundary

The website's existing cancellation function, `cancel_order_by_user`, remains separate and was not replaced by the Android-specific RPC. The website repository, website checkout, website Razorpay/Stripe configuration, website payment functions and web cancellation UI were not modified for this implementation.

Future Android changes must continue to use Android-specific function names/configuration and must not modify website endpoints or payment configuration unless the user explicitly authorizes that work.

## 7. Refund status meanings

| Status | Meaning |
|---|---|
| `requested` | Refund request created; awaiting admin review |
| `accepted` | Admin approved the request; payout still needs to be completed |
| `rejected` | Admin rejected the refund request |
| `paid` | Refund payout was recorded by the admin refund workflow; inspect gateway status to determine provider result |
| `failed` | Refund payout was recorded as failed/cancelled and requires administrator attention |

The Android UI considers gateway states `succeeded`, `processed`, and `completed` to be completed. A stored `paid` status without one of those gateway states is still displayed as processing.

## 8. 48-hour customer communication

The Android app tells the customer that BZEAD aims to credit the original payment method within 48 hours.

This wording must not be interpreted as proof that:

- the refund has already been initiated;
- admin approval has already happened;
- the payment provider has accepted the refund;
- the customer's bank has posted the credit.

The app currently shows the latest persisted refund request/gateway status. It does not run a background payment-provider status poll or guarantee automatic refresh while the app is closed.

If BZEAD wants a strict 48-hour service-level commitment, an operational process is still required to ensure requests are reviewed and payouts are initiated within that period, with escalation for failures or delays.

## 9. Current limitations and follow-up work

The following items are **not implemented or not verified** by this change:

1. **Automatic refund execution:** Cancellation creates a refund request; it does not automatically call Razorpay or Stripe to send money.
2. **Dedicated Android refund payout integration:** Android has separate Razorpay create-order and payment-verification Edge Functions, but it does not yet have a separate Android-only refund payout Edge Function. Refund payout still uses the existing shared administrator refund workflow.
3. **Automated provider webhook/status synchronization:** No new webhook or background polling process was added to keep the Android status synchronized automatically.
4. **48-hour enforcement:** The 48-hour message is a target shown to customers, not an automated SLA monitor or guaranteed settlement.
5. **Refund notifications:** Dedicated push/email notifications for refund requested, approved, paid, rejected or failed have not been added here. The existing order-cancelled notification is still created.
6. **Returns:** Return processing is outside the scope of this cancellation/refund implementation. Existing return-related app code was not redesigned in this work.
7. **End-to-end verification:** No Gradle build, live Razorpay refund, live Stripe refund, or real customer cancellation/refund test was performed as part of these commits.

## 10. Verification already performed

The following backend checks were performed after deployment:

- Confirmed the deployed Android RPC definition includes refund-request creation.
- Confirmed `authenticated` has execute permission and `anon` does not.
- Called the RPC without an authenticated user context and confirmed it returns `Not authenticated`.
- Confirmed the existing website cancellation function remains present.
- Confirmed the refund request SELECT policy allows a buyer to read their own refund request.

These checks do not replace an authenticated test order, administrator approval test, real payment-provider refund test, or Android build/test.

## 11. Operational test checklist

Use a test order and test payment credentials before production verification.

- [ ] Cancel an unpaid eligible order; confirm order becomes cancelled and no refund request is created.
- [ ] Cancel a successfully paid eligible order; confirm exactly one refund request is created with the correct amount/currency.
- [ ] Attempt cancellation for an order outside the allowed statuses; confirm the server rejects it.
- [ ] Attempt cancellation with a generated label/manifest; confirm the server rejects it.
- [ ] Attempt cancellation with a Shiprocket or Shippo shipment record; confirm the server rejects it.
- [ ] Confirm a different customer cannot cancel the order.
- [ ] Confirm the customer can read their own refund status but not another customer's refund request.
- [ ] Approve a request as an administrator; confirm Android shows approved/processing.
- [ ] Complete a test refund through the supported payment provider; confirm the saved gateway state results in Refund Completed.
- [ ] Test a rejected and a failed refund; confirm the correct status is displayed.
- [ ] Verify the customer sees the updated status after reopening/refreshing Order Details.
- [ ] Run the Android Gradle build and relevant tests.
- [ ] Verify the website cancellation and checkout flows remain unchanged.

---

**Implementation summary:** Android has separate app-side API integrations, an Android-specific cancellation RPC, and Android-specific Razorpay create-order/payment-verification Edge Functions with their own configuration entries. These Android endpoints are kept separate from the website's existing endpoints and payment configuration. Both applications still use the same Supabase project/database and shared order/refund records; the administrator refund review/payout workflow is also shared. Successful paid cancellations create a refund request, and Android Order Details displays the latest saved refund status and BZEAD's 48-hour credit target. Actual refund execution and provider settlement remain administrator/payment-provider operations and require end-to-end testing.
