# RX / Wireless DeX 60

Android screen sender + tablet receiver prototype.

## Modules

- `:app` — install on the **sending phone** (Redmi). It captures the screen with Android MediaProjection, encodes H.264 using MediaCodec, and sends it over a TCP connection.
- `:receiver` — install on the **receiving tablet** (Galaxy Tab A8). Open the **RX Network Receiver** launcher entry, start the receiver, and use the shown IPv4 address in the sender app.

## First test (Wi-Fi)

1. Put both devices on the same Wi-Fi network.
2. Open **RX Network Receiver** on the tablet and tap **ALICIYI BAŞLAT**.
3. Note the tablet IPv4 address shown on screen.
4. Open **RX Screen Sender** on the phone, enter that IP, tap start, and approve Android's screen-capture prompt.
5. The sender currently streams H.264 video at 1280×720 / 60 fps target over TCP port 5000.

This is a prototype transport, not a certified Miracast/Wi-Fi Display sink. It does not make the tablet appear in the phone's system Cast list.

## USB connection reality

The stream uses IP networking, so USB works only when Android exposes a network path between the two devices (for example, a compatible USB-Ethernet adapter pair or a supported USB-tethering arrangement). A plain USB-C-to-USB-C cable or USB-C-to-USB-A OTG cable does **not** automatically create a host-to-host network or video input. The Tab A8 USB-C port is not an HDMI input. The receiver shows all active IPv4 interfaces so a USB-network address can be selected when the Android devices/adapters expose one.

Both cable styles are listed as physical connection options, but direct cable video without a supported IP/USB networking path is not implemented and cannot be promised on these Android models.

## Audio and recording

This first transport build carries video only. It does not yet transmit internal game audio or microphone audio, and it does not include an in-app MP4 recorder. For a quick test recording, use the tablet's built-in screen recorder while the receiver is displaying the stream. A later version can add audio capture and an in-app recorder after the basic video path is tested on the actual devices.

## Build

GitHub Actions builds:
- `app/build/outputs/apk/debug/app-debug.apk` — sender
- `receiver/build/outputs/apk/debug/receiver-debug.apk` — receiver

Builds are debug APKs and are not Play Store release-signed packages.

## Limitations

- MediaProjection requires the user to approve screen capture on every new session.
- Android may block protected/DRM content.
- Actual latency and frame rate depend on the hardware encoder, decoder, Wi-Fi or USB-network link, and thermal conditions.
- The app has not been validated on the Redmi Note 14 Pro+ 5G and Galaxy Tab A8 hardware yet.
