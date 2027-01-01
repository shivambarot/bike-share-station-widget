package io.github.shivambarot.bikewidget;

import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

final class Http {
    /** The server answered and said no, so asking again straight away will not help. */
    static final class Refused extends IOException {
        Refused(int code) {
            super("HTTP " + code);
        }
    }

    private Http() {}

    /** Downloads text, giving up at the deadline (in SystemClock.elapsedRealtime time). */
    static String get(String url, long deadline) throws IOException {
        int left = (int) Math.max(500, deadline - SystemClock.elapsedRealtime());
        HttpURLConnection http = (HttpURLConnection) new URL(url).openConnection();
        http.setConnectTimeout(Math.min(3000, left));
        http.setReadTimeout(Math.min(4000, left));
        http.setUseCaches(false);
        try {
            int code = http.getResponseCode();
            if (code >= 400 && code < 500) throw new Refused(code);
            if (code != 200) throw new IOException("HTTP " + code);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = http.getInputStream()) {
                byte[] buffer = new byte[16384];
                int n;
                while ((n = in.read(buffer)) > 0) {
                    out.write(buffer, 0, n);
                    if (SystemClock.elapsedRealtime() > deadline) throw new IOException("Too slow");
                }
            }
            return out.toString("UTF-8");
        } finally {
            http.disconnect();
        }
    }
}
