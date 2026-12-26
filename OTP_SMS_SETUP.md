# Fast2SMS OTP Setup Guide (Cyber Raksha AI)

Until an SMS gateway API key is configured on the Render backend, **the Android app intentionally shows "SMS verification is coming soon"** and lets users continue unverified. This is truthful by design — no fake OTP prompt or simulated SMS delivery is shown.

## Step 1: Create & Configure Fast2SMS
1. Create an account at https://www.fast2sms.com/.
2. Complete any required KYC / DLT sender verification that Fast2SMS requires for the **OTP route** (`route: "otp"`).
3. Add minimal SMS credits to your wallet.
4. Copy your **API Authorization Key** from **Dev API** in the Fast2SMS dashboard.

## Step 2: Set the Environment Variable on Render
1. Open **https://dashboard.render.com** → service **`cyberraksha-backend`** → **Environment**.
2. Add a new environment variable:
   - Key: `FAST2SMS_API_KEY`
   - Value: *(paste your Fast2SMS API key)*
3. Click **Save Changes** (Render automatically redeploys with the new env var).
4. **Never** commit `FAST2SMS_API_KEY` to GitHub, paste it into the APK, include it in screenshots, or share it in chat.

## Step 3: Verify Live Delivery
1. Open the Cyber Raksha AI app → **Settings** → tap **Verify mobile**.
2. The backend checks `FAST2SMS_API_KEY` and sends a 6-digit cryptographic OTP over SMS:
   - If dispatched: backend returns `telecom_delivered: true`, and the app opens the 6-digit OTP dialog (10-min expiry, max 3 attempts, 30s resend cooldown, 5 sends/day cap).
   - If not dispatched (missing key or gateway error): backend returns `telecom_delivered: false`, and the app shows **"SMS verification is coming soon"** with a **Continue** button.
3. If an SMS does not arrive, inspect Render logs for `FAST2SMS_FAILED status=<code>` (masked number only — OTP is never logged) and check the Fast2SMS delivery report dashboard.

## Security Details
- OTPs are stored as **salted HMAC-SHA256 digests** (`users.mobile_otp VARCHAR(128)`), never in plaintext.
- Verification uses constant-time `hmac.compare_digest`.
- Legacy plaintext OTP rows are cleared automatically during startup migration.
- Rate limits: **30-second cooldown** between sends and **5 OTPs/day** per user (HTTP `429`).
- Wrong OTP attempts lock/invalidate the code after **3 incorrect entries**; codes expire after **10 minutes**.
