# Technical backlog (from security review, Dec 2026)

The biggest hole is not on the phone: whoever owns the Apps Script and the APP_KEY can fake approvals and heartbeats. The partner must own the script.

1. **Partner-owned backend + per-device secret.** Pair by QR so the phone owner never sees the key. Show versionCode in every alert email.
2. **Clock-proof unlock windows.** Today, setting the clock back keeps a window open. Use SystemClock.elapsedRealtime + boot count, take the start from the server's decided time, alert on ACTION_TIME_CHANGED.
3. **Heartbeat from the accessibility service** on screen unlock and every 10 min while the screen is on. Server alerts on "phone in use but silent" instead of wall-clock silence (fixes Doze false alarms). Buffer tamper events offline.
4. **Guard Settings pages** for our Accessibility entry, Device admin and App info, plus an instant alert from onUnbind. Sideload build only (violates Play policy).
5. **Multi-window and browser blocking.** Check getWindows() for split screen and PiP; read the browser URL bar so instagram.com is blocked too.
6. **More heartbeat fields:** ADB enabled, developer options, battery-optimization exemption, extra users / Private Space.
7. **Backend hardening:** JS-button confirm page (link scanners don't run JS), request expiry, HMAC + nonce, POST instead of GET.
8. **Onboarding for OEM battery killers** (Samsung, Xiaomi autostart) and developer verification registration.

Known bypasses that can't be fixed without device owner: safe mode, factory reset, secondary users, ADB.
