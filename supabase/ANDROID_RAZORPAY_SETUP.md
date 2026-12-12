# Android international Razorpay checkout

These functions are Android-only. They do not replace or modify the website's Stripe checkout or the existing INR Razorpay functions.

## Functions

- `android-razorpay-create-order`: authenticates the Supabase user and creates a Razorpay order in the requested destination currency.
- `android-razorpay-verify-payment`: verifies the Razorpay signature, fetches the payment directly from Razorpay, checks the actual captured currency and amount against the recovered server-priced order, and settles/recoveries the order idempotently.

Both functions require these existing Supabase secrets:

- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `ANDROID_RAZORPAY_WEBHOOK_SECRET`
- Supabase's `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY`

No Razorpay secret is shipped in the Android app.

## Razorpay Dashboard webhook

To recover an order if Android is closed after payment capture, add a separate webhook in the Razorpay Dashboard:

- URL: `https://aiiefgjfftmerayihpbv.supabase.co/functions/v1/android-razorpay-verify-payment`
- Events: `payment.captured`, `order.paid`, and `payment.failed`
- Secret: use the value configured as Supabase `ANDROID_RAZORPAY_WEBHOOK_SECRET`. This is separate from the website's existing `RAZORPAY_WEBHOOK_SECRET`.

Do not replace the existing website webhook. Keep the current website webhook URL and Stripe configuration unchanged.

## Merchant requirement

Razorpay must have International Payments enabled for the merchant account. Razorpay validates the requested currency against its supported currencies and merchant eligibility when creating the order.

## Currency amounts

The Android app sends Razorpay amounts in the currency's minor unit. Zero-decimal currencies are rounded to whole units; three-decimal currencies are sent with the final decimal digit zero, following Razorpay's amount rules.
