package lt.tvcast.displayreceiver;

import android.app.Activity;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.Bundle;\nimport android.provider.Settings;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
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
    private TextView status;
    private SurfaceView video;
    private MediaCodec decoder;
    private Surface surface;
    private Thread serverThread;
    private volatile ServerSocket activeServer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(1024, 1024);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(8, 13, 25));
        root.setPadding(18, 18, 18, 18);
        TextView title = new TextView(this);
        title.setText("RX • NETWORK RECEIVER");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        status = new TextView(this);
        status.setTextColor(0xFF8DE6CF);
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        status.setText("Alıcı hazır değil");
        root.addView(status);
        video = new SurfaceView(this);
        video.getHolder().addCallback(this);
        root.addView(video, new LinearLayout.LayoutParams(-1, 0, 1));
        Button start = new Button(this);
        start.setText("ALICIYI BAŞLAT");
        start.setOnClickListener(v -> startServer());
        root.addView(start);
        Button stop = new Button(this);
        stop.setText("DURDUR");
        stop.setOnClickListener(v -> stopServer());
        root.addView(stop);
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
                        if (result.length() > 0) result.append("  /  ");
                        result.append(a.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) { }
        return result.length() == 0 ? "IP bulunamadı" : result.toString();
    }

    private void startServer() {
        if (!running.compareAndSet(false, true)) return;
        status.setText("Dinleniyor • " + localAddresses() + " • TCP " + PORT);
        serverThread = new Thread(() -> {
            try (ServerSocket server = new ServerSocket(PORT)) {
                activeServer = server;
                server.setReuseAddress(true);
                while (running.get()) {
                    try (Socket client = server.accept()) {
                        client.setTcpNoDelay(true);
                        runSession(client);
                    } catch (Exception e) {
                        if (running.get()) updateStatus("Bağlantı hatası: " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                updateStatus("Sunucu açılamadı: " + e.getMessage());
            } finally {
                activeServer = null;
                running.set(false);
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
                if (width < 1 || height < 1 || width > 3840 || height > 2160 ||
                    c0len < 0 || c0len > 65536 || c1len < 0 || c1len > 65536) throw new IOException("Geçersiz video başlığı");
                byte[] c0 = new byte[c0len];
                byte[] c1 = new byte[c1len];
                in.readFully(c0); in.readFully(c1);
                long surfaceDeadline = System.currentTimeMillis() + 5000;
                while (surface == null && System.currentTimeMillis() < surfaceDeadline) Thread.sleep(50);
                if (surface == null) throw new IOException("Görüntü yüzeyi hazır değil");
                releaseDecoder();
                MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
                if (c0len > 0) f.setByteBuffer("csd-0", java.nio.ByteBuffer.wrap(c0));
                if (c1len > 0) f.setByteBuffer("csd-1", java.nio.ByteBuffer.wrap(c1));
                if (android.os.Build.VERSION.SDK_INT >= 30) f.setInteger(MediaFormat.KEY_LOW_LATENCY, 1);
                decoder = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
                decoder.configure(f, surface, null, 0);
                decoder.start();
                configured = true;
                updateStatus("Bağlandı • " + width + "×" + height);
            } else if (type == 1) {
                long pts = in.readLong();
                int flags = in.readInt();
                int size = in.readInt();
                if (!configured || size < 0 || size > 4 * 1024 * 1024) throw new IOException("Geçersiz video paketi");
                byte[] frame = new byte[size];
                in.readFully(frame);
                queueFrame(frame, pts, flags);
            } else {
                throw new IOException("Bilinmeyen paket");
            }
        }
        releaseDecoder();
        updateStatus("Bağlantı sona erdi • " + localAddresses());
    }

    private void queueFrame(byte[] bytes, long pts, int flags) {
        if (decoder == null) return;
        try {
            int index = decoder.dequeueInputBuffer(10000);
            if (index >= 0) {
                java.nio.ByteBuffer input = decoder.getInputBuffer(index);
                input.clear();
                if (bytes.length > input.capacity()) return;
                input.put(bytes);
                decoder.queueInputBuffer(index, 0, bytes.length, pts, flags);
            }
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int out;
            while ((out = decoder.dequeueOutputBuffer(info, 0)) >= 0) decoder.releaseOutputBuffer(out, true);
        } catch (Exception e) {
            updateStatus("Çözme hatası: " + e.getMessage());
        }
    }

    private void releaseDecoder() {
        try { if (decoder != null) { decoder.stop(); decoder.release(); } } catch (Exception ignored) { }
        decoder = null;
    }

    private void updateStatus(String value) { runOnUiThread(() -> status.setText(value)); }
    private void stopServer() { running.set(false); try { if (activeServer != null) activeServer.close(); } catch (Exception ignored) { } try { if (serverThread != null) serverThread.interrupt(); } catch (Exception ignored) { } releaseDecoder(); updateStatus("Durduruldu"); }
    @Override public void surfaceCreated(SurfaceHolder holder) { surface = holder.getSurface(); }
    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) { }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { surface = null; releaseDecoder(); }
    @Override protected void onDestroy() { stopServer(); super.onDestroy(); }
}
