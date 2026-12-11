# EmailJS Setup Guide for Manus AI

- **Connected EmailJS Services:**
  - SMTP Primary: `service_s0rzl1u`
  - Gmail Alternate: `service_822suop`
- **Configured Templates:**
  - SMTP Primary Template: `template_ikwx20n`
  - Gmail Alternate Template: `template_pb7ehva`
- **Expected Template Variables:**
  `to_email`, `to_name`, `subject`, `title`, `message`, `cta_text`, `cta_url`

---

## Checklist for Manus AI

1. In **Manus's Chrome browser**, open `https://dashboard.emailjs.com/admin/account/security` and ensure **Allow EmailJS API for non-browser applications** (**Server-side**) is turned **ON**.
2. Verify **Vercel Environment Variables** contain:
   - `EMAILJS_SERVICE_ID` (`service_s0rzl1u`)
   - `EMAILJS_TEMPLATE_ID` (`template_ikwx20n`)
   - `EMAILJS_PUBLIC_KEY`
   - `EMAILJS_PRIVATE_KEY` (Sensitive)
3. Alternatively, after logging into **HOMIGO Admin Panel -> Integrations -> EmailJS**, enter `EMAILJS_PRIVATE_KEY` into the write-only secret input (stored only in `secrets/emailjs`, unreadable by mobile clients).
4. Click **Send Test Email** on **Admin -> Integrations** and confirm a `200 OK` delivery result in the UI and In-App Console.
