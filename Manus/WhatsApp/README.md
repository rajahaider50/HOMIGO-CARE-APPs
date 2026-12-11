# WhatsApp OTP & SMS Coming Soon Guide for Manus AI

- **Active Adapter Mode:** Bot-Keep HTTP adapter (when configured) + Demo Mode fallback (`123456`).
- **Configured Bot-Keep Endpoint:**
  - Base URL: `https://whatsapp-otp.bot-keep.xyz`
  - Path: `/api/v1/send-otp`
  - Auth Header: `x-api-key`
  - Request Body: `{ "number": "923495031007" }`

---

## Current Auth Behavior Across Mobile Apps

1. **WhatsApp OTP:** Uses `/api/otp/send` and `/api/otp/verify`. When `settings/app.demoMode` is `true` (or Demo Mode phones are tested), OTP `123456` verifies cleanly so reviewers and pitch judges are never blocked. When live WhatsApp credentials are configured in Vercel (`WHATSAPP_BASE_URL`, `WHATSAPP_TOKEN`) or Admin Integrations (`secrets/whatsapp`) and Demo Mode is toggled off, `/api/otp/send` dispatches real messages through Bot-Keep / configured gateway.
2. **SMS OTP (`Coming Soon`):** Both Patient and Professional login screens display an explicit **SMS OTP — Coming Soon** option/banner informing users that SMS carrier delivery is coming soon and directing them to WhatsApp OTP, Email & Password, or Google Sign-In.

## Checklist for Manus AI

1. Verify `WHATSAPP_BASE_URL` in Vercel (or save Base URL & token in **Admin -> Integrations -> WhatsApp**).
2. If you have an active Bot-Keep API key, store it only in Vercel `WHATSAPP_TOKEN` or Admin write-only secrets (`secrets/whatsapp`), never in git.
3. Keep `demoMode: true` enabled unless live Bot-Keep OTP send + verification is confirmed end-to-end.
4. Test **Send Test WhatsApp** inside **Admin -> Integrations** to verify gateway connectivity.
