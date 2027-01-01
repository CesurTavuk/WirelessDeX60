# Wireless DeX 60 – BlackScreen Fix (v0.2.0)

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
1. Install WirelessDeX60_Receiver_v0.2.0.apk on the receiving tablet.
2. Enable Wi-Fi and grant Nearby devices permission when asked.
3. Open the app and tap Start.
4. On Redmi, open system Cast / Wireless display and scan for the receiver.

The receiver may not appear in every manufacturer's Quick Settings shortcut. The app cannot
override firmware-level discovery restrictions.


## Black-screen fixes in v0.2.0
- Wait up to 15 seconds for a valid TextureView Surface before starting video decoding. A missing Surface now ends the session with a log message instead of silently decoding to nowhere.
- H.264 initialization waits for SPS, PPS and an IDR frame, then passes SPS/PPS as MediaCodec codec-specific data.
- The normal H.264 receiver format is initialized as 1920×1080. The HEVC high-resolution mode remains 2560×1440.
- This build still needs testing on the actual Galaxy Tab A8 and Redmi phone; the build succeeding does not by itself prove that Miracast video is displayed correctly.

Build outputs: WirelessDeX60_BlackScreenFix_v0.2.0.zip and WirelessDeX60_Receiver_v0.2.0.apk.
