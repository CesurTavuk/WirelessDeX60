package lt.tvcast.displayreceiver;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Enumeration;
import java.util.concurrent.atomic.AtomicBoolean;

public class NetworkReceiverActivity extends Activity implements SurfaceHolder.Callback {
    private static final int PORT = 5000;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private TextView status, ipText, statusDot;
    private Button startButton, stopButton;
    private SurfaceView video;
    private MediaCodec decoder;
    private Surface surface;
    private Thread serverThread;
    private volatile ServerSocket activeServer;
    private volatile long receivedPackets = 0;
    private volatile long renderedFrames = 0;

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable shape(int color, int radius, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeColor != 0) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private TextView label(String value, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(width), height < 0 ? height : dp(height));
    }

    @Override public void onCreate(Bundle stateBundle) {
        super.onCreate(stateBundle);
        getWindow().setStatusBarColor(Color.rgb(9, 15, 29));
        getWindow().setNavigationBarColor(Color.rgb(9, 15, 29));
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(16));
        root.setBackgroundColor(Color.rgb(9, 15, 29));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.VERTICAL);
        TextView brand = label("WIRELESS DEX 60", 12, 0xFF6FA8FF, true);
        TextView title = label("RX Alıcı", 30, Color.WHITE, true);
        TextView subtitle = label("Telefon ekranını bu tablette görüntüle", 13, 0xFF9EACC4, false);
        header.addView(brand);
        header.addView(title, lp(-1, -2));
        header.addView(subtitle, lp(-1, -2));
        root.addView(header, lp(-1, -2));

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        statusCard.setBackground(shape(0xFF14243A, 16, 0xFF263B58));
        statusCard.setOrientation(LinearLayout.HORIZONTAL);
        statusDot = label("●", 16, 0xFFFFC266, true);
        status = label("Hazır • Alıcı henüz başlatılmadı", 13, 0xFFE6EDF8, true);
        status.setMaxLines(5);
        status.setMinLines(2);
        statusCard.addView(statusDot, lp(25, -2));
        statusCard.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams statusParams = lp(-1, -2);
        statusParams.topMargin = dp(18);
        root.addView(statusCard, statusParams);

        LinearLayout ipCard = new LinearLayout(this);
        ipCard.setOrientation(LinearLayout.VERTICAL);
        ipCard.setPadding(dp(15), dp(13), dp(15), dp(13));
        ipCard.setBackground(shape(0xFF111D30, 16, 0xFF263B58));
        TextView ipCaption = label("TABLET BAĞLANTI ADRESİ", 10, 0xFF8FA5C4, true);
        ipCard.addView(ipCaption);
        ipText = label(localAddresses(), 19, Color.WHITE, true);
        ipText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams ipParams = lp(-1, -2);
        ipParams.topMargin = dp(5);
        ipCard.addView(ipText, ipParams);
        TextView port = label("TCP PORT  •  " + PORT, 11, 0xFF71D9C0, true);
        LinearLayout.LayoutParams portParams = lp(-1, -2);
        portParams.topMargin = dp(5);
        ipCard.addView(port, portParams);

        Button copy = new Button(this);
        copy.setText("IP ADRESİNİ KOPYALA");
        copy.setTextSize(11);
        copy.setOnClickListener(v -> {
            String address = localAddresses();
            if (!address.contains(".")) {
                Toast.makeText(this, "Önce Wi-Fi bağlantısını kontrol et", Toast.LENGTH_SHORT).show();
                return;
            }
            String first = address.split("\\s*/\\s*")[0];
            ClipboardManager clipboard = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("Tablet IP", first));
            Toast.makeText(this, "IP kopyalandı: " + first, Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams copyParams = lp(-1, 42);
        copyParams.topMargin = dp(8);
        ipCard.addView(copy, copyParams);
        LinearLayout.LayoutParams ipCardParams = lp(-1, -2);
        ipCardParams.topMargin = dp(12);
        root.addView(ipCard, ipCardParams);

        LinearLayout videoHeader = new LinearLayout(this);
        videoHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView videoTitle = label("CANLI GÖRÜNTÜ", 12, 0xFFB9C8DD, true);
        TextView videoHint = label("H.264", 10, 0xFF71D9C0, true);
        videoHeader.addView(videoTitle, new LinearLayout.LayoutParams(0, -2, 1));
        videoHeader.addView(videoHint);
        LinearLayout.LayoutParams vhParams = lp(-1, -2);
        vhParams.topMargin = dp(15);
        root.addView(videoHeader, vhParams);

        video = new SurfaceView(this);
        video.setBackground(shape(0xFF050A12, 14, 0xFF263B58));
        video.getHolder().addCallback(this);
        LinearLayout.LayoutParams videoParams = new LinearLayout.LayoutParams(-1, 0, 1);
        videoParams.topMargin = dp(7);
        videoParams.bottomMargin = dp(12);
        root.addView(video, videoParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        startButton = new Button(this);
        startButton.setText("ALICIYI BAŞLAT");
        startButton.setTextSize(12);
        startButton.setOnClickListener(v -> startServer());
        stopButton = new Button(this);
        stopButton.setText("DURDUR");
        stopButton.setTextSize(12);
        stopButton.setEnabled(false);
        stopButton.setOnClickListener(v -> stopServer());
        actions.addView(startButton, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        stopParams.leftMargin = dp(9);
        actions.addView(stopButton, stopParams);
        root.addView(actions, lp(-1, 52));

        TextView footer = label("Telefon ve tablet aynı Wi-Fi ağında olmalı. Telefona yukarıdaki IP adresini gir.", 11, 0xFF8495AE, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = lp(-1, -2);
        footerParams.topMargin = dp(9);
        root.addView(footer, footerParams);
        final boolean[] fullscreen = new boolean[] { false };
        video.setOnClickListener(v -> {
            fullscreen[0] = !fullscreen[0];
            int visibility = fullscreen[0] ? View.GONE : View.VISIBLE;
            header.setVisibility(visibility);
            statusCard.setVisibility(visibility);
            ipCard.setVisibility(visibility);
            videoHeader.setVisibility(visibility);
            actions.setVisibility(visibility);
            footer.setVisibility(visibility);
            root.setPadding(fullscreen[0] ? 0 : dp(20), fullscreen[0] ? 0 : dp(18),
                    fullscreen[0] ? 0 : dp(20), fullscreen[0] ? 0 : dp(16));
            getWindow().getDecorView().setSystemUiVisibility(fullscreen[0]
                    ? (View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
                    : 0);
            Toast.makeText(this, fullscreen[0] ? "Tam ekran • çıkmak için görüntüye dokun" : "Normal görünüm", Toast.LENGTH_SHORT).show();
        });
        setContentView(root);
    }

    private String localAddresses() {
        StringBuilder result = new StringBuilder();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<java.net.InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress a = addresses.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        if (result.length() > 0) result.append(" / ");
                        result.append(a.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) { }
        return result.length() == 0 ? "Wi-Fi IP bulunamadı" : result.toString();
    }

    private void startServer() {
        if (!running.compareAndSet(false, true)) return;
        ipText.setText(localAddresses());
        setStatus("Başlatılıyor…", 0xFFFFC266);
        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        serverThread = new Thread(() -> {
            try (ServerSocket server = new ServerSocket(PORT)) {
                server.setReuseAddress(true);
                activeServer = server;
                updateStatus("Bağlantı bekleniyor • TCP " + PORT, 0xFF71D9C0);
                while (running.get()) {
                    try (Socket client = server.accept()) {
                        client.setTcpNoDelay(true);
                        updateStatus("Telefon bağlandı • veri başlığı bekleniyor", 0xFF71D9C0);
                        runSession(client);
                    } catch (Exception e) {
                        if (running.get()) updateStatus("RX HATASI • " + describeError(e), 0xFFFF8A8A);
                    }
                }
            } catch (IOException e) {
                updateStatus("Sunucu açılamadı: " + e.getMessage(), 0xFFFF8A8A);
            } finally {
                activeServer = null;
                running.set(false);
                runOnUiThread(() -> { startButton.setEnabled(true); stopButton.setEnabled(false); });
            }
        }, "rx-network-server");
        serverThread.start();
    }

    private void runSession(Socket client) throws Exception {
        DataInputStream in = new DataInputStream(client.getInputStream());
        boolean configured = false;
        while (running.get() && !client.isClosed()) {
            int type;
            try { type = in.readUnsignedByte(); } catch (IOException end) { break; }
            if (type == 0) {
                int width = in.readInt();
                int height = in.readInt();
                int c0len = in.readInt();
                int c1len = in.readInt();
                if (width < 1 || height < 1 || width > 3840 || height > 2160 || c0len < 0 || c0len > 65536 || c1len < 0 || c1len > 65536) throw new IOException("Geçersiz video başlığı");
                updateStatus("Video başlığı alındı • " + width + "×" + height + "\nKodlayıcı bilgisi okunuyor…", 0xFF71D9C0);
                byte[] c0 = new byte[c0len];
                byte[] c1 = new byte[c1len];
                in.readFully(c0); in.readFully(c1);
                byte[][] config = normalizeCodecConfig(c0, c1);
                c0 = config[0];
                c1 = config[1];
                waitingForKeyFrame = true;
                long deadline = System.currentTimeMillis() + 5000;
                while (surface == null && System.currentTimeMillis() < deadline) Thread.sleep(50);
                if (surface == null) throw new IOException("Görüntü yüzeyi 5 saniyede hazır olmadı");
                updateStatus("Video yüzeyi hazır • decoder kuruluyor…", 0xFF71D9C0);
                releaseDecoder();
                MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
                if (c0len > 0) f.setByteBuffer("csd-0", java.nio.ByteBuffer.wrap(c0));
                if (c1len > 0) f.setByteBuffer("csd-1", java.nio.ByteBuffer.wrap(c1));
                // Do not force KEY_LOW_LATENCY: some device decoders reject this optional parameter.
                configureDecoderWithFallback(f, surface);
                decoder.start();
                configured = true;
                receivedPackets = 0;
                renderedFrames = 0;
                updateStatus("Decoder hazır • ilk kare bekleniyor (" + width + " × " + height + ")", 0xFF71D9C0);
            } else if (type == 1) {
                long pts = in.readLong();
                int flags = in.readInt();
                int size = in.readInt();
                if (!configured || size < 0 || size > 4 * 1024 * 1024) throw new IOException("Geçersiz video paketi");
                byte[] frame = new byte[size];
                in.readFully(frame);
                receivedPackets++;
                queueFrame(frame, pts, flags);
                if (receivedPackets == 1 || receivedPackets % 60 == 0) {
                    updateStatus("Paket: " + receivedPackets + " • çizilen kare: " + renderedFrames, 0xFF71D9C0);
                }
            } else throw new IOException("Bilinmeyen paket");
        }
        releaseDecoder();
        if (running.get()) updateStatus("Telefon bağlantısı kesildi • tekrar bağlanması bekleniyor", 0xFFFFC266);
    }

    private void configureDecoderWithFallback(MediaFormat format, Surface target) throws Exception {
        StringBuilder failures = new StringBuilder();
        MediaCodecInfo[] infos = new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos();
        for (MediaCodecInfo info : infos) {
            if (info.isEncoder()) continue;
            boolean supportsAvc = false;
            for (String type : info.getSupportedTypes()) {
                if (MediaFormat.MIMETYPE_VIDEO_AVC.equalsIgnoreCase(type)) {
                    supportsAvc = true;
                    break;
                }
            }
            if (!supportsAvc) continue;

            MediaCodec candidate = null;
            try {
                updateStatus("H.264 decoder deneniyor: " + info.getName(), 0xFF71D9C0);
                candidate = MediaCodec.createByCodecName(info.getName());
                candidate.configure(format, target, null, 0);
                decoder = candidate;
                updateStatus("Decoder seçildi: " + info.getName(), 0xFF71D9C0);
                return;
            } catch (Exception e) {
                if (failures.length() > 0) failures.append(" | ");
                failures.append(info.getName()).append(": ").append(e.getClass().getSimpleName());
                if (e instanceof MediaCodec.CodecException) {
                    MediaCodec.CodecException ce = (MediaCodec.CodecException)e;
                    failures.append(" ").append(ce.getDiagnosticInfo())
                            .append(" (").append(ce.getErrorCode()).append(")");
                } else if (e.getMessage() != null) {
                    failures.append(" ").append(e.getMessage());
                }
                if (candidate != null) {
                    try { candidate.release(); } catch (Exception ignored) { }
                }
            }
        }
        throw new IOException("Hiçbir H.264 decoder yapılandırılamadı: " + failures);
    }

    private volatile boolean waitingForKeyFrame = true;

    // MediaCodec AVC csd normally uses Annex-B start codes. Some encoders instead expose
    // an AVCDecoderConfigurationRecord (avcC); convert both forms to Annex-B SPS/PPS.
    private byte[][] normalizeCodecConfig(byte[] csd0, byte[] csd1) throws IOException {
        if (csd0.length > 0 && (csd0[0] & 0xFF) == 1 && csd0.length >= 7) {
            int p = 5;
            int spsCount = csd0[p++] & 0x1F;
            java.io.ByteArrayOutputStream sps = new java.io.ByteArrayOutputStream();
            java.io.ByteArrayOutputStream pps = new java.io.ByteArrayOutputStream();
            for (int i = 0; i < spsCount; i++) {
                if (p + 2 > csd0.length) throw new IOException("Bozuk AVC SPS başlığı");
                int n = ((csd0[p] & 0xFF) << 8) | (csd0[p + 1] & 0xFF); p += 2;
                if (n <= 0 || p + n > csd0.length) throw new IOException("Bozuk AVC SPS verisi");
                sps.write(new byte[]{0,0,0,1}); sps.write(csd0, p, n); p += n;
            }
            if (p >= csd0.length) throw new IOException("AVC PPS başlığı eksik");
            int ppsCount = csd0[p++] & 0xFF;
            for (int i = 0; i < ppsCount; i++) {
                if (p + 2 > csd0.length) throw new IOException("Bozuk AVC PPS başlığı");
                int n = ((csd0[p] & 0xFF) << 8) | (csd0[p + 1] & 0xFF); p += 2;
                if (n <= 0 || p + n > csd0.length) throw new IOException("Bozuk AVC PPS verisi");
                pps.write(new byte[]{0,0,0,1}); pps.write(csd0, p, n); p += n;
            }
            return new byte[][]{sps.toByteArray(), pps.toByteArray()};
        }
        return new byte[][]{ensureAnnexB(csd0), ensureAnnexB(csd1)};
    }

    private byte[] ensureAnnexB(byte[] data) throws IOException {
        if (data == null || data.length == 0) return new byte[0];
        boolean hasStart = data.length >= 3 && data[0] == 0 && data[1] == 0
                && (data[2] == 1 || (data.length >= 4 && data[2] == 0 && data[3] == 1));
        if (hasStart) return data;
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(data.length + 4);
        out.write(new byte[]{0,0,0,1}); out.write(data);
        return out.toByteArray();
    }

    private void drainDecoderOutput(long timeoutUs) {
        if (decoder == null) return;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        try {
            int out = decoder.dequeueOutputBuffer(info, timeoutUs);
            while (out >= 0) {
                boolean hasImage = info.size > 0;
                decoder.releaseOutputBuffer(out, true);
                if (hasImage) {
                    renderedFrames++;
                    if (renderedFrames == 1) updateStatus("CANLI GÖRÜNTÜ GELDİ • ilk kare ekrana çizildi", 0xFF71D9C0);
                }
                out = decoder.dequeueOutputBuffer(info, 0);
            }
            if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                updateStatus("Decoder görüntü formatı: " + decoder.getOutputFormat(), 0xFF71D9C0);
            }
        } catch (MediaCodec.CodecException e) {
            updateStatus("Decoder çıkış hatası • " + e.getDiagnosticInfo() + " • kod=" + e.getErrorCode(), 0xFFFF8A8A);
        }
    }

    private void queueFrame(byte[] bytes, long pts, int flags) throws Exception {
        if (decoder == null || bytes.length == 0) return;
        try {
            // Do not feed inter frames until a key frame has initialized the decoder.
            if (waitingForKeyFrame) {
                if ((flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) == 0) return;
                waitingForKeyFrame = false;
                updateStatus("İlk H.264 ana kare alındı • çözülüyor…", 0xFF71D9C0);
            }

            int index = decoder.dequeueInputBuffer(10000);
            if (index < 0) {
                drainDecoderOutput(10000);
                index = decoder.dequeueInputBuffer(10000);
            }
            if (index < 0) throw new IOException("Decoder giriş tamponu 20 ms içinde hazır olmadı");
            java.nio.ByteBuffer input = decoder.getInputBuffer(index);
            if (input == null) throw new IOException("Decoder giriş tamponu alınamadı");
            if (bytes.length > input.capacity()) throw new IOException("Video paketi decoder tamponundan büyük: " + bytes.length);
            input.clear();
            input.put(bytes);
            // KEY_FRAME is encoder metadata, not a decoder input flag.
            decoder.queueInputBuffer(index, 0, bytes.length, pts, 0);
            drainDecoderOutput(10000);
        } catch (MediaCodec.CodecException e) {
            String detail = "CodecException • " + e.getDiagnosticInfo()
                    + " • kod=" + e.getErrorCode()
                    + " • kurtarılabilir=" + e.isRecoverable()
                    + " • geçici=" + e.isTransient();
            updateStatus(detail, 0xFFFF8A8A);
            throw e;
        } catch (Exception e) {
            updateStatus("GÖRÜNTÜ ÇÖZME HATASI • " + e.getClass().getSimpleName() + ": " + (e.getMessage() == null ? "Ayrıntı yok" : e.getMessage()), 0xFFFF8A8A);
            throw e;
        }
    }

    private String describeError(Throwable error) {
        StringBuilder detail = new StringBuilder(error.getClass().getSimpleName());
        String message = error.getMessage();
        if (message != null && !message.trim().isEmpty()) detail.append(": ").append(message);
        if (error instanceof MediaCodec.CodecException) {
            MediaCodec.CodecException codec = (MediaCodec.CodecException) error;
            if (android.os.Build.VERSION.SDK_INT >= diagnosticApi()) {
                detail.append("\nTanılama: ").append(codec.getDiagnosticInfo());
                detail.append("\nKod: ").append(codec.getErrorCode());
                detail.append(" • kurtarılabilir: ").append(codec.isRecoverable());
                detail.append(" • geçici: ").append(codec.isTransient());
            }
        }
        return detail.toString();
    }

    private int diagnosticApi() { return 21; }

    private void releaseDecoder() {
        try { if (decoder != null) { decoder.stop(); decoder.release(); } } catch (Exception ignored) { }
        decoder = null;
    }

    private void setStatus(String value, int color) {
        status.setText(value);
        statusDot.setTextColor(color);
    }

    private void updateStatus(String value, int color) {
        runOnUiThread(() -> setStatus(value, color));
    }

    private void stopServer() {
        running.set(false);
        try { if (activeServer != null) activeServer.close(); } catch (Exception ignored) { }
        try { if (serverThread != null) serverThread.interrupt(); } catch (Exception ignored) { }
        releaseDecoder();
        if (status != null) setStatus("Durduruldu", 0xFFFFC266);
        if (startButton != null) startButton.setEnabled(true);
        if (stopButton != null) stopButton.setEnabled(false);
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { surface = holder.getSurface(); }
    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) { }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { surface = null; releaseDecoder(); }
    @Override protected void onDestroy() { stopServer(); super.onDestroy(); }
}
