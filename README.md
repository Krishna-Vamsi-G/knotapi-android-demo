# Knot SDK Android Demo

A lightweight Android demo app for testing and debugging the [Knot API](https://docs.knotapi.com) Android SDK. It handles session creation, opens the SDK, and displays all SDK events in a real-time log.

## What it does

1. **Config Screen** — Enter your `client_id`, `secret`, and select environment (Production / Development)
2. **Auto Session** — Creates a Knot API session automatically when the main screen loads
3. **Quick Merchants** — One-tap buttons for DoorDash (19), Uber (10), Instacart (40), Lyft (42)
4. **Custom Merchant** — Enter any merchant ID and open the SDK
5. **Event Log** — Scrollable terminal-style log showing all SDK callbacks (`onSuccess`, `onError`, `onExit`, `onEvent`) with timestamps and full event data
6. **Session Management** — "New Session" button to manually refresh

## Requirements

- Android 5.0+ (API 21)
- Knot API credentials (`client_id` + `secret`) from [dashboard.knotapi.com](https://dashboard.knotapi.com)

## Setup

1. Clone the repo
2. Open in Android Studio
3. Build and run on a device or emulator
4. Enter your Knot API credentials on the config screen
5. Tap any merchant or enter a custom merchant ID to open the SDK

## Tech

- Kotlin
- Knot Android SDK 3.0.2
- OkHttp
- Coroutines
- Material Design
