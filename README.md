# Newt Weather

A private weather app for Android, part of the Newt family (built from
[newt-android-template](https://github.com/sec-newt/newt-android-template)), using the
National Weather Service's free forecast service. Large text, high contrast, and words
next to every icon, following the [house style](NEWT_STYLE.md).

> **A personal project, in early development.** US only (NOAA's coverage).

## What it does

- **Now:** the temperature from the nearest weather station, today's high or tonight's low
  (↑ warm / ↓ cool colors), and the conditions with an icon.
- **Places:** tap the place name at the top (or ⋮ → **Places**). Tap **+ Add a place** and type
  a city ("Paris, TX") or a ZIP; save as many as you like. Tap a place to show its forecast;
  the one showing has a ✓, and 🗑 removes one. If a name fits more than one town
  (Springfield), you pick from a list. The place showing is the one Newt Home shows and the
  one warnings come from.
- **Alerts:** NOAA watches, warnings and advisories for the place showing, with what to do. A
  notification only for **Warnings**, and only if you turn it on: the forecast asks once,
  and after that the switch is in ⋮ → **Settings**. If it's on but Android has blocked the
  app's notifications, the forecast says so in red, with a button to fix it.
- **Updating:** "Updated 14:05" under the place name says how old the forecast is. Pull the
  screen down, or ⋮ → **Update now**, to get a fresh one.
- **Next 7 days:** each day's high, low, chance of rain and icon; tap a day for NOAA's
  full written forecast and the wind. With big text, a day whose name won't fit beside
  the high and low shows them underneath instead, so the name isn't split mid-word.
- Refreshes about every 45 minutes in the background, and keeps the last forecast so it
  still shows offline.
- **Black ICE colors:** follows Newt Home. Type `ice on` at Newt Home's prompt and this app
  uses the same neon cyan-on-black colors in dark mode; `ice off` goes back to Tokyo Night.
  Light mode stays as it is.

## Privacy

- **Your places stay on the phone.** A city or ZIP is turned into map coordinates using
  Census Bureau tables built into the app, so no location permission and no lookup service. Only those
  coordinates go to the National Weather Service, to get the forecast.
- The only place the app connects to is `api.weather.gov`. No ads, analytics, Google Play
  Services or accounts.
- **Sharing with Newt Home:** temperatures, conditions and active warnings (not the ZIP or
  place) are readable only by apps signed with the Newt key, through a signature permission
  nobody is ever asked for. Newt Home shows the weather without internet of its own. The
  shared format is documented in `share/ForecastShare.kt`.

See [PLAN.md](PLAN.md) for the plan and [SECURITY.md](SECURITY.md) for security details.

## Install

Releases are built and signed by GitHub Actions. Install and update with Obtainium from
this repository's Releases page.
