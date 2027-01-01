# Wireless DeX 60 Receiver

Experimental Miracast / Wi-Fi Display sink for Android 11+ devices, adapted from
[p3perLTU/wireless-display-receiver](https://github.com/p3perLTU/wireless-display-receiver)
under its MIT license (see UPSTREAM-LICENSE-MIT.txt).

This module implements Wi-Fi Direct discovery and the Miracast RTSP/RTP receive path in user space.
It is **not** Samsung's system Second Screen feature and cannot force Android's Quick Settings Cast
UI to list the tablet. Device firmware, Wi-Fi Direct behavior, and the sending phone's Miracast
implementation determine whether discovery and connection work.

The upstream project was tested on Android TV, not Galaxy Tab A8. The Tab A8 build is experimental
and needs real-device testing. It does not require root, but OEM firmware may block the Wi-Fi Direct
or Miracast role needed for a successful session.

## Use
1. Install receiver-debug.apk on the receiving tablet.
2. Enable Wi-Fi and grant Nearby devices permission when asked.
3. Open the app and tap Start.
4. On Redmi, open system Cast / Wireless display and scan for the receiver.

The receiver may not appear in every manufacturer's Quick Settings shortcut. The app cannot
override firmware-level discovery restrictions.
