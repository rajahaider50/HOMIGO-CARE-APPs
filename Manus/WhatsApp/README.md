# WhatsApp OTP & SMS Coming Soon Guide for Manus AI

- **Current Status:** **DEFERRED — DO NOT ACTIVATE LIVE GATEWAY**
- **Active Behavior:** Demo Mode (`demoMode: true`, OTP `123456`) stays active on `/api/otp/send` and `/api/otp/verify`.
- **SMS OTP:** Explicitly marked **Coming Soon** in both Patient and Professional login screens.

---

## Policy Constraint

Per project owner directive, **WhatsApp integration remains deferred and must not be activated** during this synchronization cycle. Keep `demoMode: true` enabled and do **not** configure or enable live `WHATSAPP_TOKEN` delivery unless the project owner explicitly reopens WhatsApp integration in a later milestone.

- Users who want real sign-in/sign-up today should use **Email & Password** or **Continue with Google**, or test OTP journeys via Demo Mode (`123456`).
