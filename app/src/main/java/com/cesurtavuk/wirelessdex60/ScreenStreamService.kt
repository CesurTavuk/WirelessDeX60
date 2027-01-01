package com.cesurtavuk.wirelessdex60

import android.app.*
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaCodec
import android.media.MediaFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.view.Surface
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class ScreenStreamService : Service() {
    private val running = AtomicBoolean(false)
    private var projection: MediaProjection? = null
    private var codec: MediaCodec? = null
    private var display: VirtualDisplay? = null
    private var socket: Socket? = null
    private var output: DataOutputStream? = null
    private var width = 1920
    private var height = 1080
    private var fps = 60

    override fun onBind(intent: Intent?): IBinder? = null

    private fun report(message: String) {
        getSharedPreferences("rx_stream", MODE_PRIVATE).edit().putString("status", message).apply()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotification()
        if (running.compareAndSet(false, true)) {
            report("Ekran yakalama hazırlanıyor…")
            Thread({ stream(intent) { stopSelf() } }, "rx-screen-stream").start()
        }
        return START_NOT_STICKY
    }

    private fun createNotification() {
        val channelId = "rx_stream"
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(channelId, "RX ekran aktarımı", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("RX ekran aktarımı")
            .setContentText("Ekran görüntüsü aktarılıyor")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(9, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(9, notification)
    }

    private fun stream(intent: Intent?, done: () -> Unit) {
        try {
            val host = intent?.getStringExtra("host")?.trim().orEmpty()
            width = intent?.getIntExtra("width", 1920) ?: 1920
            height = intent?.getIntExtra("height", 1080) ?: 1080
            fps = intent?.getIntExtra("fps", 60) ?: 60
            require(host.isNotBlank()) { "Tablet IP adresi boş." }
            val resultCode = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
            @Suppress("DEPRECATION")
            val data = intent?.getParcelableExtra<Intent>("projectionData")
            require(data != null && resultCode == Activity.RESULT_OK) { "Ekran yakalama izni alınamadı." }
            report("Tablet bağlantısı deneniyor: $host:5000")
            socket = Socket()
            socket!!.tcpNoDelay = true
            socket!!.connect(InetSocketAddress(host, 5000), 7000)
            socket!!.sendBufferSize = 2 * 1024 * 1024
            output = DataOutputStream(socket!!.getOutputStream())
            report("Tablet bağlandı. Görüntü kodlayıcı hazırlanıyor…")

            val manager = getSystemService(MediaProjectionManager::class.java)
            projection = manager.getMediaProjection(resultCode, data)
            projection!!.registerCallback(object : MediaProjection.Callback() {}, Handler(Looper.getMainLooper()))
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 5_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                // Avoid forcing optional low-latency encoder parameters on devices that reject them.
            }
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec!!.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface: Surface = codec!!.createInputSurface()
            codec!!.start()
            display = projection!!.createVirtualDisplay("RX-Capture", width, height, resources.displayMetrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, inputSurface, null, null)

            val info = MediaCodec.BufferInfo()
            report("Bağlandı • ${width}p ${fps} FPS aktarım başladı")
            while (running.get()) {
                val index = codec!!.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = codec!!.outputFormat
                    val c0 = f.getByteBuffer("csd-0")?.let { b -> ByteArray(b.remaining()).also { b.get(it) } } ?: ByteArray(0)
                    val c1 = f.getByteBuffer("csd-1")?.let { b -> ByteArray(b.remaining()).also { b.get(it) } } ?: ByteArray(0)
                    synchronized(output!!) {
                        output!!.writeByte(0); output!!.writeInt(width); output!!.writeInt(height)
                        output!!.writeInt(c0.size); output!!.writeInt(c1.size)
                        output!!.write(c0); output!!.write(c1); output!!.flush()
                    }
                } else if (index >= 0) {
                    val buffer = codec!!.getOutputBuffer(index)
                    if (buffer != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val bytes = ByteArray(info.size)
                        buffer.position(info.offset); buffer.limit(info.offset + info.size); buffer.get(bytes)
                        synchronized(output!!) {
                            output!!.writeByte(1); output!!.writeLong(info.presentationTimeUs)
                            output!!.writeInt(info.flags); output!!.writeInt(bytes.size)
                            output!!.write(bytes); output!!.flush()
                        }
                    }
                    codec!!.releaseOutputBuffer(index, false)
                }
            }
        } catch (e: Exception) {
            val detail = when (e) {
                is java.net.ConnectException -> "Bağlantı reddedildi. Tablet RX sunucusu/port 5000 erişilebilir değil."
                is java.net.SocketTimeoutException -> "Bağlantı zaman aşımına uğradı. Aynı Wi-Fi ağında olduklarını kontrol et."
                is java.net.UnknownHostException -> "IP adresi çözümlenemedi: ${e.message}"
                is java.net.NoRouteToHostException -> "Tablete ağ yolu bulunamadı. Wi-Fi/VPN/erişim yalıtımını kontrol et."
                else -> "${e.javaClass.simpleName}: ${e.message ?: "Ayrıntı yok"}"
            }
            report("BAĞLANTI HATASI • $detail")
        } finally {
            try { output?.close() } catch (_: Exception) {}
            try { socket?.close() } catch (_: Exception) {}
            try { display?.release() } catch (_: Exception) {}
            try { codec?.stop(); codec?.release() } catch (_: Exception) {}
            try { projection?.stop() } catch (_: Exception) {}
            running.set(false)
            done()
        }
    }

    override fun onDestroy() {
        running.set(false)
        try { socket?.close() } catch (_: Exception) {}
        super.onDestroy()
    }
}
