# DGV6 SMS-Bridge (Android Studio Project)

This application is a simple SMS listener that forwards incoming SMS messages to a web endpoint for automation purposes (e.g., Print Hub universal EPIN fulfillment).

## Features
- Listens for incoming SMS messages.
- Forwards SMS content and sender to a configurable Webhook URL.
- Uses a Secret Token for simple authentication with the backend.

## How to use
1. Open this folder as a project in **Android Studio**.
2. Build and run the app on an Android device with a SIM card.
3. In the app settings, enter your **Webhook URL** (e.g., `https://yourdomain.com/web/api/endpoint.php`) and your **Secret Token** (found in your Super Admin panel).
4. Save the settings.
5. Ensure the app has permission to **Receive SMS**.
6. The app will now automatically forward incoming SMS messages to your server.

## Backend Compatibility
This app is compatible with the `web/api/endpoint.php` file in the Philmore Codes V6 script.
