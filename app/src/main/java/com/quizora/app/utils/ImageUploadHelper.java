package com.quizora.app.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Quizora 2.0 Image Upload Utility.
 * Safely processes content:// URIs from Android Photo Picker / GetContent.
 * - Extracts real display names and MIME types via ContentResolver.
 * - Safely samples and compresses large camera photos to satisfy the backend 5MB limit without OOM.
 * - Leaves correctly-sized images intact.
 * - Cleans up streams and memory properly.
 */
public class ImageUploadHelper {

    private static final String TAG = "ImageUploadHelper";
    public static final long MAX_BACKEND_BYTES = 1900 * 1024; // 1.9 MB hard ceiling for InfinityFree hosting
    private static final long SAFE_RAW_THRESHOLD = 1500 * 1024; // 1.5 MB threshold before re-encoding
    private static final int MAX_DIMENSION = 1600; // Max dimension for crisp downsampling under 1.5MB

    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static class PreparedImage {
        private final byte[] bytes;
        private final String fileName;
        private final String mimeType;
        private final long fileSize;
        private final Bitmap thumbnail;

        public PreparedImage(@NonNull byte[] bytes, @NonNull String fileName, @NonNull String mimeType, @Nullable Bitmap thumbnail) {
            this.bytes = bytes;
            this.fileName = fileName;
            this.mimeType = mimeType;
            this.fileSize = bytes.length;
            this.thumbnail = thumbnail;
        }

        public byte[] getBytes() {
            return bytes;
        }

        public String getFileName() {
            return fileName;
        }

        public String getMimeType() {
            return mimeType;
        }

        public long getFileSize() {
            return fileSize;
        }

        @Nullable
        public Bitmap getThumbnail() {
            return thumbnail;
        }
    }

    public interface PrepareCallback {
        void onSuccess(@NonNull PreparedImage preparedImage);
        void onError(@NonNull String errorMessage);
    }

    /**
     * Asynchronously process a selected URI into a production-safe upload payload.
     */
    public static void prepareImageForUpload(
            @NonNull Context context,
            @NonNull Uri uri,
            @NonNull PrepareCallback callback
    ) {
        final Context appContext = context.getApplicationContext();

        executor.execute(() -> {
            try {
                ContentResolver resolver = appContext.getContentResolver();

                // 1. Resolve MIME type
                String mimeType = resolver.getType(uri);
                if (mimeType == null || mimeType.trim().isEmpty()) {
                    mimeType = "image/jpeg";
                }
                mimeType = mimeType.toLowerCase(Locale.US);

                // Normalise non-standard mime types
                if (mimeType.contains("png")) {
                    mimeType = "image/png";
                } else if (mimeType.contains("webp")) {
                    mimeType = "image/webp";
                } else {
                    mimeType = "image/jpeg";
                }

                // 2. Resolve original filename
                String originalName = queryDisplayName(resolver, uri);
                String safeExtension = mimeType.equals("image/png") ? ".png" : (mimeType.equals("image/webp") ? ".webp" : ".jpg");
                String sanitizedBase = "attachment_" + System.currentTimeMillis();

                if (originalName != null && !originalName.trim().isEmpty()) {
                    String base = originalName.replaceAll("[^a-zA-Z0-9_\\-\\.]", "_");
                    if (base.contains(".")) {
                        sanitizedBase = base.substring(0, base.lastIndexOf('.'));
                    } else {
                        sanitizedBase = base;
                    }
                }
                String finalFileName = sanitizedBase + safeExtension;

                // 3. Inspect raw stream length
                byte[] rawBytes = readStreamToBytes(resolver, uri);
                if (rawBytes == null || rawBytes.length == 0) {
                    postError(callback, "Selected image could not be read.");
                    return;
                }

                // If within safe limit (<= 1.5MB) and dimensions within bounds, use as-is
                BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
                boundsOpts.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length, boundsOpts);

                int width = boundsOpts.outWidth;
                int height = boundsOpts.outHeight;

                if (width <= 0 || height <= 0) {
                    postError(callback, "Selected file is not a valid image.");
                    return;
                }

                if (rawBytes.length <= SAFE_RAW_THRESHOLD && width <= MAX_DIMENSION && height <= MAX_DIMENSION) {
                    Bitmap thumb = generateThumbnail(rawBytes);
                    PreparedImage result = new PreparedImage(rawBytes, finalFileName, mimeType, thumb);
                    postSuccess(callback, result);
                    return;
                }

                // 4. Large image or oversized camera shot: Downscale and compress safely
                int inSampleSize = 1;
                while ((width / inSampleSize) > MAX_DIMENSION || (height / inSampleSize) > MAX_DIMENSION) {
                    inSampleSize *= 2;
                }

                BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
                decodeOpts.inSampleSize = inSampleSize;
                decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565; // Saves 50% heap memory

                Bitmap bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length, decodeOpts);
                if (bitmap == null) {
                    postError(callback, "Unable to decode image for upload.");
                    return;
                }

                // Compress to JPEG under 1.5MB limit
                int quality = 82;
                ByteArrayOutputStream outStream = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outStream);

                while (outStream.size() > SAFE_RAW_THRESHOLD && quality > 40) {
                    outStream.reset();
                    quality -= 12;
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outStream);
                }

                byte[] compressedBytes = outStream.toByteArray();
                bitmap.recycle();

                if (compressedBytes.length > MAX_BACKEND_BYTES) {
                    postError(callback, "Image file is too large (exceeds server limit).");
                    return;
                }

                String finalJpegName = sanitizedBase + ".jpg";
                Bitmap thumb = generateThumbnail(compressedBytes);
                PreparedImage result = new PreparedImage(compressedBytes, finalJpegName, "image/jpeg", thumb);
                postSuccess(callback, result);

            } catch (Throwable t) {
                Log.e(TAG, "Error preparing image for upload", t);
                postError(callback, "Failed to prepare image: " + (t.getMessage() != null ? t.getMessage() : "Unknown error"));
            }
        });
    }

    @Nullable
    private static String queryDisplayName(ContentResolver resolver, Uri uri) {
        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index != -1) {
                    return cursor.getString(index);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    @Nullable
    private static byte[] readStreamToBytes(ContentResolver resolver, Uri uri) {
        InputStream is = null;
        ByteArrayOutputStream buffer = null;
        try {
            is = resolver.openInputStream(uri);
            if (is == null) return null;
            buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            long total = 0;
            long maxLimit = 25 * 1024 * 1024; // 25MB ceiling on raw stream read to prevent OOM
            while ((read = is.read(chunk, 0, chunk.length)) != -1) {
                buffer.write(chunk, 0, read);
                total += read;
                if (total > maxLimit) {
                    return null; // File way too large
                }
            }
            buffer.flush();
            return buffer.toByteArray();
        } catch (Throwable t) {
            Log.e(TAG, "Failed reading input stream", t);
            return null;
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (Throwable ignored) {}
            }
            if (buffer != null) {
                try {
                    buffer.close();
                } catch (Throwable ignored) {}
            }
        }
    }

    @Nullable
    public static Bitmap generateThumbnail(@Nullable byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) return null;
        try {
            BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
            boundsOpts.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, boundsOpts);

            int width = boundsOpts.outWidth;
            int height = boundsOpts.outHeight;
            if (width <= 0 || height <= 0) return null;

            int sample = 1;
            while ((width / sample) > 256 || (height / sample) > 256) {
                sample *= 2;
            }

            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sample;
            decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565;

            return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, decodeOpts);
        } catch (Throwable t) {
            Log.w(TAG, "Failed generating thumbnail: " + t.getMessage());
            return null;
        }
    }

    private static void postSuccess(PrepareCallback callback, PreparedImage image) {
        mainHandler.post(() -> callback.onSuccess(image));
    }

    private static void postError(PrepareCallback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
