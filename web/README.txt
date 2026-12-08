SwarnaDesk — Standalone Offline Web App (Windows Desktop & Android PWA)
=======================================================================

Zero Firebase. Zero Google Sign-In. 100% Offline-Ready (IndexedDB + localStorage).

OPTION 1 — Instant Offline Use on Windows (Zero Setup):
  Just double-click `index.html` in this `web/` folder to open SwarnaDesk in
  Chrome or Edge. All data saves automatically on your PC.

OPTION 2 — Install as a Standalone Windows Desktop App / Android Mobile App (PWA):
  1. Serve this `web/` folder locally (or host on any static host / GitHub Pages):
       Windows PowerShell / CMD inside this folder:
         python -m http.server 8080
       OR with Node.js:
         npx serve .
  2. Open http://localhost:8080 in Google Chrome or Microsoft Edge.
  3. Click the "Install SwarnaDesk App" banner (or the Install icon in the
     browser address bar) to install SwarnaDesk as a standalone Desktop App on
     Windows or Mobile App on Android!

USB PENDRIVE BACKUP & RESTORE (Compatible with SwarnaDesk Android APK!):
  - Go to Settings -> "Export Full Backup (.json)" to save your entire shop
    database (Shop Settings, GST Bills, Girvi Loans, Stock & Customers) directly
    onto a USB Pendrive or folder.
  - Go to Settings -> "Import / Restore Backup (.json)" on any Windows PC or
    Android phone to restore all records offline.
