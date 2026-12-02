# Huawei wheel compatibility test build

This Android-only fork is based on CrossDesk `v1.7.8-1` (2026-12-01).
Server and Windows host code/protocols are unchanged.

## Install and try

The signed Debug APK installs as **CrossDesk MatePad**, package
`cn.crossdesk.mobile.matepad`, beside the official app. It has separate device
identity, settings and saved passwords; it does not migrate or delete the
official application's data. GitHub Actions builds and signs it with its test
debug key. A later build with a different test key cannot update it in place.
Keep the official app for rollback rather than uninstalling it.

1. Install the Debug artifact from the fork's **Build Android** Actions run.
2. Configure the same self-hosted server and port used by your official client.
3. In **Settings → Mouse control**, enable **Huawei wheel compatibility**.
   The same toggle is available in the connected session's floating menu.
4. Move the physical mouse over the remote page once, then try the wheel.
5. Compare with the toggle off. Check slow/fast scroll in both directions,
   first notch after leaving the mouse stationary, left/right click, dragging,
   ordinary finger taps/swipes, two-finger zoom/scroll and session reconnect.

## What changes

Some Huawei firmware reports a Bluetooth wheel as touchscreen-sourced
`TOOL_TYPE_UNKNOWN` down/move/up events with no buttons or scroll axes.
The opt-in converter runs before ordinary touch/native-touch processing.
It requires one unknown pointer at the last genuine unpressed mouse position
and a vertical sequence on one device/pointer. Real finger and mouse events
keep their existing paths. Normal `ACTION_SCROLL` events are not converted.

Wheel distance uses Android's `getScaledVerticalScrollFactor()` in view pixels,
not a hard-coded 144-pixel calibration. It accumulates partial notches and sends
whole signed steps through the existing wheel sender without moving/clicking
the remote pointer. A tentative tap or a sequence rejected before producing
scroll replays its retained down; cancellation and focus/input resets clear it.

This is a candidate based on native event measurements reported in
[RustDesk PR #17231](https://github.com/rustdesk/rustdesk/pull/17231), not a claim
of testing on this user's MatePad. The converter is an independent Java
implementation. Huawei firmware that sends no preceding genuine mouse hover,
different device/tool metadata or another notch distance needs additional
device evidence. An accessibility-generated UNKNOWN vertical gesture exactly
at the mouse anchor can also match; keep the toggle off unless needed.

## Build and validation

All APK compilation runs on GitHub Actions; no Android toolchain is installed
or run on the user's Windows computer. The existing `build-android.yml` workflow
builds both variants; Debug uses the separate test application ID, Release
remains unsigned under the upstream ID and is not the installable test artifact.
Debug assembly depends on `testDebugUnitTest`, which exercises the recorded
half-step shape, both directions, density/scroll factors, taps, real input,
multitouch, rejected sequences, cancellation and device changes.

The artifact includes the source revision and build instructions under its
open-source information page. The fork's source is available at
https://github.com/duolaJohn/crossdesk/tree/matepad-wheel-compat.
