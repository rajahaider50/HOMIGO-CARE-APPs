# Cloudinary Setup Guide for Manus AI

- **Cloud Name:** `dv3auxvfg`
- **Plan:** Cloudinary Free (currently reports ~7 assets, ~5.25 MB used)
- **Architecture:** Mobile apps **never** store Cloudinary API secrets. Patients and Professionals request short-lived signed upload signatures from `POST /api/upload/sign`, upload directly to Cloudinary, and Admins fetch short-lived signed URLs (`expiresInSec = 300`) for private credential documents (`type: "authenticated"`).

---

## Checklist for Manus AI

1. If accessing Cloudinary via connector fails or lacks credential scopes, open **Manus's Chrome browser** -> `https://console.cloudinary.com` and select cloud `dv3auxvfg`.
2. Go to **Settings -> Security / Access Keys** and ensure **Vercel Environment Variables** match:
   - `CLOUDINARY_CLOUD_NAME=dv3auxvfg`
   - `CLOUDINARY_API_KEY` (Sensitive)
   - `CLOUDINARY_API_SECRET` (Sensitive — rotate if any key was exposed in prior logs/chats)
3. Verify **Admin -> Integrations** (or `GET /api/health`) shows **Cloudinary: Connected**.
4. Test signed upload flow from the Patient Profile or Professional Document Upload flow (requires Admin API accessible without Vercel SSO blocking).
