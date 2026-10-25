package com.quizora.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight, safe asynchronous image loader with memory caching and error fallbacks.
 * Quizora 2.0
 */
public class ImageLoaderHelper {

    private static final int CACHE_SIZE = (int) (Runtime.getRuntime().maxMemory() / 1024) / 8;
    private static final LruCache<String, Bitmap> memoryCache = new LruCache<String, Bitmap>(CACHE_SIZE) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
        }
    };

    private static final ExecutorService executor = Executors.newFixedThreadPool(3);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void loadImage(Context context, String urlString, ImageView imageView, @DrawableRes int fallbackRes) {
        if (imageView == null) return;

        if (urlString == null || urlString.trim().isEmpty()) {
            imageView.setImageResource(fallbackRes);
            return;
        }

        String fullUrl = urlString.trim();
        if (!fullUrl.startsWith("http://") && !fullUrl.startsWith("https://")) {
            String base = com.quizora.app.api.ApiClient.getBaseUrl();
            if (base == null || base.isEmpty()) {
                base = com.quizora.app.api.ApiClient.DEFAULT_BASE_URL;
            }
            if (!base.endsWith("/")) base += "/";
            fullUrl = base + fullUrl.replaceFirst("^/", "");
        }

        final String url = fullUrl;

        // 1. Check memory cache
        Bitmap cached = memoryCache.get(url);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        final int placeholder = fallbackRes != 0 ? fallbackRes : com.quizora.app.R.drawable.ic_image_placeholder;

        // Set fallback while loading
        imageView.setImageResource(placeholder);
        imageView.setTag(url);

        final Context appContext = context != null ? context.getApplicationContext() : null;

        // 2. Fetch asynchronously using OkHttpClient for reliable session/user-agent support
        executor.execute(() -> {
            Bitmap bitmap = null;
            try {
                okhttp3.OkHttpClient client = appContext != null 
                        ? com.quizora.app.api.ApiClient.getOkHttpClient(appContext)
                        : new okhttp3.OkHttpClient();

                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(url)
                        .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8,*/*;q=0.5")
                        .get()
                        .build();

                try (okhttp3.Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful() && response.body() != null) {
                        try (InputStream is = response.body().byteStream()) {
                            bitmap = BitmapFactory.decodeStream(is);
                        }
                    } else if (url.contains("/uploads/complaints/cmp_")) {
                        // Resilient fallback: Stream through backend API endpoint if static access blocked
                        String fileName = url.substring(url.lastIndexOf('/') + 1);
                        String base = com.quizora.app.api.ApiClient.getBaseUrl();
                        if (base == null || base.isEmpty()) base = com.quizora.app.api.ApiClient.DEFAULT_BASE_URL;
                        if (!base.endsWith("/")) base += "/";
                        String fallbackUrl = base + "api/complaints/attachment.php?file=" + fileName;
                        okhttp3.Request fallbackReq = new okhttp3.Request.Builder()
                                .url(fallbackUrl)
                                .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8,*/*;q=0.5")
                                .get()
                                .build();
                        try (okhttp3.Response streamResp = client.newCall(fallbackReq).execute()) {
                            if (streamResp.isSuccessful() && streamResp.body() != null) {
                                try (InputStream is2 = streamResp.body().byteStream()) {
                                    bitmap = BitmapFactory.decodeStream(is2);
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                }
            } catch (Throwable t) {
                android.util.Log.w("ImageLoader", "Failed to fetch image from " + url + ": " + t.getMessage());
            }

            final Bitmap loaded = bitmap;
            mainHandler.post(() -> {
                if (loaded != null) {
                    memoryCache.put(url, loaded);
                    if (url.equals(imageView.getTag())) {
                        imageView.setImageBitmap(loaded);
                    }
                } else {
                    if (url.equals(imageView.getTag())) {
                        imageView.setImageResource(placeholder);
                    }
                }
            });
        });
    }
}
