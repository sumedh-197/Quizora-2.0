package com.quizora.app.api;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.quizora.app.activities.AuthActivity;
import com.quizora.app.session.SessionManager;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {
    private final Context context;
    private final SessionManager sessionManager;
    private final AppCookieJar cookieJar;
    private static final AtomicBoolean sSessionExpiredTriggered = new AtomicBoolean(false);

    public AuthInterceptor(Context context, SessionManager sessionManager) {
        this(context, sessionManager, null);
    }

    public AuthInterceptor(Context context, SessionManager sessionManager, AppCookieJar cookieJar) {
        this.context = context != null ? context.getApplicationContext() : null;
        this.sessionManager = sessionManager;
        this.cookieJar = cookieJar;
    }

    public static void resetSessionExpiredFlag() {
        sSessionExpiredTriggered.set(false);
    }

    private static volatile String sInfinityTestCookie = null;

    private String getTestCookie() {
        if (cookieJar != null) {
            String jarCookie = cookieJar.getTestCookie();
            if (jarCookie != null && !jarCookie.isEmpty()) {
                return jarCookie;
            }
        }
        if (sInfinityTestCookie != null && !sInfinityTestCookie.isEmpty()) {
            return sInfinityTestCookie;
        }
        if (context != null) {
            android.content.SharedPreferences sp = context.getSharedPreferences("quizora_net", Context.MODE_PRIVATE);
            sInfinityTestCookie = sp.getString("infinity_test_cookie", null);
        }
        return sInfinityTestCookie;
    }

    private void saveTestCookie(String host, String cookie) {
        sInfinityTestCookie = cookie;
        if (cookieJar != null && host != null && !host.isEmpty()) {
            cookieJar.setTestCookie(host, cookie);
        }
        if (context != null && cookie != null) {
            android.content.SharedPreferences sp = context.getSharedPreferences("quizora_net", Context.MODE_PRIVATE);
            sp.edit().putString("infinity_test_cookie", cookie).apply();
        }
    }

    @Override
    public Response intercept(Interceptor.Chain chain) throws IOException {
        String token;
        Request original = chain.request();
        Request.Builder requestBuilder = original.newBuilder();
        String path = original.url().encodedPath();
        boolean isImageRequest = path.contains("/uploads/")
                || path.contains("/attachment.php")
                || path.endsWith(".jpg") || path.endsWith(".jpeg")
                || path.endsWith(".png") || path.endsWith(".webp")
                || path.endsWith(".gif");
        boolean isPublicEndpoint = path.endsWith("/api/classes.php")
                || path.endsWith("/version.php")
                || path.contains("/auth/login.php")
                || path.contains("/auth/register.php")
                || path.contains("/auth/verify_otp.php")
                || path.contains("/auth/resend_otp.php")
                || path.contains("/auth/forgot_password.php")
                || path.contains("/auth/reset_password.php");

        if (!isPublicEndpoint && this.sessionManager != null && (token = this.sessionManager.getSessionToken()) != null && !token.trim().isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + token.trim());
        }
        String testCookie = getTestCookie();
        if (testCookie != null && !testCookie.isEmpty()) {
            requestBuilder.header("Cookie", "__test=" + testCookie);
        }
        if (!isImageRequest) {
            requestBuilder.header("Accept", "application/json");
        } else {
            requestBuilder.header("Accept", "image/*, */*");
        }
        requestBuilder.header("User-Agent", "Quizora-Android/2.0.0");
        Request request = requestBuilder.build();

        android.util.Log.d("QuizoraNet", "--> " + request.method() + " " + request.url() + " [Public: " + isPublicEndpoint + ", Cookie: " + (testCookie != null) + "]");
        Response response = chain.proceed(request);
        android.util.Log.d("QuizoraNet", "<-- HTTP " + response.code() + " " + response.message() + " for " + request.url());

        // Bounded multi-step challenge resolver (handles multi-step anti-bot flows, e.g. ?i=1, ?i=2)
        int challengeAttempt = 0;
        final int MAX_CHALLENGE_ATTEMPTS = 3;

        while (challengeAttempt < MAX_CHALLENGE_ATTEMPTS) {
            String contentType = response.header("Content-Type");
            String peekBody = null;
            try {
                okhttp3.ResponseBody body = response.peekBody(1024 * 32);
                peekBody = body.string();
            } catch (Exception ignored) {}

            boolean isChallenge = peekBody != null && (peekBody.contains("slowAES") || peekBody.contains("toNumbers") || peekBody.contains("aes.js"));
            if (!isChallenge) {
                break;
            }

            challengeAttempt++;
            android.util.Log.i("QuizoraNet", "Detected InfinityFree anti-bot challenge (stage " + challengeAttempt + "). Solving...");
            String cookieVal = solveInfinityChallenge(peekBody);
            if (cookieVal == null || cookieVal.isEmpty()) {
                android.util.Log.w("QuizoraNet", "Could not solve challenge at stage " + challengeAttempt);
                break;
            }

            String targetHost = response.request().url().host();
            saveTestCookie(targetHost, cookieVal);
            android.util.Log.i("QuizoraNet", "Solved __test cookie: " + cookieVal.substring(0, Math.min(8, cookieVal.length())) + "...");

            String redirectUrl = extractRedirectUrl(peekBody, response.request().url().toString());
            if (redirectUrl != null && redirectUrl.startsWith("http://")) {
                redirectUrl = "https://" + redirectUrl.substring(7);
            }

            // CRITICAL HOSTING ANTI-BOT FLOW:
            // InfinityFree / OpenResty challenge redirects (location.href = "...?i=1") MUST be completed
            // via a GET request (mirroring browser navigation). Sending a POST with request body directly to
            // "?i=1" causes OpenResty to reject with HTTP 400 Bad Request.
            //
            // If the original request is non-GET (e.g. Admin/Student Login POST), we execute a GET handshake to
            // the redirectUrl first to complete anti-bot authorization with the reverse proxy.
            // Then, we replay the original POST request to its clean URL (without "?i=1") using the verified cookie.
            boolean isOriginalGet = original.method().equalsIgnoreCase("GET");

            if (!isOriginalGet && redirectUrl != null && !redirectUrl.isEmpty()) {
                android.util.Log.i("QuizoraNet", "Performing GET challenge handshake to: " + redirectUrl);
                Request handshakeReq = new Request.Builder()
                        .url(redirectUrl)
                        .header("Accept", "application/json, text/html, */*")
                        .header("User-Agent", "Quizora-Android/2.0.0")
                        .header("Cookie", "__test=" + cookieVal)
                        .get()
                        .build();

                Response handshakeResp = chain.proceed(handshakeReq);
                String hsPeek = null;
                try {
                    okhttp3.ResponseBody hb = handshakeResp.peekBody(1024 * 32);
                    hsPeek = hb.string();
                } catch (Exception ignored) {}

                // Check if handshake triggered a secondary challenge stage (e.g. ?i=2)
                boolean hsIsChallenge = hsPeek != null && (hsPeek.contains("slowAES") || hsPeek.contains("toNumbers") || hsPeek.contains("aes.js"));
                if (hsIsChallenge) {
                    String stage2Cookie = solveInfinityChallenge(hsPeek);
                    if (stage2Cookie != null && !stage2Cookie.isEmpty()) {
                        cookieVal = stage2Cookie;
                        saveTestCookie(targetHost, cookieVal);
                        String stage2Redirect = extractRedirectUrl(hsPeek, handshakeResp.request().url().toString());
                        if (stage2Redirect != null) {
                            if (stage2Redirect.startsWith("http://")) stage2Redirect = "https://" + stage2Redirect.substring(7);
                            handshakeResp.close();
                            Request stage2Req = new Request.Builder()
                                    .url(stage2Redirect)
                                    .header("Accept", "application/json, text/html, */*")
                                    .header("User-Agent", "Quizora-Android/2.0.0")
                                    .header("Cookie", "__test=" + cookieVal)
                                    .get()
                                    .build();
                            handshakeResp = chain.proceed(stage2Req);
                        }
                    }
                }
                handshakeResp.close();
                android.util.Log.i("QuizoraNet", "Completed GET challenge handshake. Replaying original " + original.method() + " to " + original.url());
            }

            Request.Builder retryBuilder = original.newBuilder()
                    .header("User-Agent", "Quizora-Android/2.0.0")
                    .header("Cookie", "__test=" + cookieVal);
            if (!isImageRequest) {
                retryBuilder.header("Accept", "application/json");
            } else {
                retryBuilder.header("Accept", "image/*, */*");
            }

            if (!isPublicEndpoint && this.sessionManager != null && (token = this.sessionManager.getSessionToken()) != null && !token.trim().isEmpty()) {
                retryBuilder.header("Authorization", "Bearer " + token.trim());
            }
            if (isOriginalGet && redirectUrl != null && !redirectUrl.isEmpty()) {
                retryBuilder.url(redirectUrl);
            }

            response.close();
            response = chain.proceed(retryBuilder.build());
            android.util.Log.i("QuizoraNet", "<-- Post-challenge stage " + challengeAttempt + " HTTP " + response.code() + " for " + response.request().url());
        }

        // Diagnostic log and check on final response
        String finalContentType = response.header("Content-Type");
        String finalPeekBody = null;
        try {
            okhttp3.ResponseBody body = response.peekBody(1024 * 32);
            finalPeekBody = body.string();
        } catch (Exception ignored) {}

        boolean finalHasHtmlTag = finalPeekBody != null && (finalPeekBody.trim().startsWith("<") || finalPeekBody.contains("<html") || finalPeekBody.contains("<script"));
        boolean finalIsHtml = (finalContentType != null && finalContentType.toLowerCase().contains("text/html")) || finalHasHtmlTag;

        // Diagnostic log for academic classes
        if (path.contains("classes.php")) {
            String snippet = finalPeekBody != null ? finalPeekBody.replaceAll("\\s+", " ").trim() : "empty";
            if (snippet.length() > 100) snippet = snippet.substring(0, 100) + "...";
            android.util.Log.i("QuizoraNet", "Academic Classes API [HTTP " + response.code() + "] Content-Type: " + finalContentType + ", Body: " + snippet);
        }

        // If it is still HTML on an API endpoint expecting JSON, don't pass HTML to Gson
        if (!isImageRequest && response.isSuccessful() && (finalIsHtml || (finalPeekBody != null && !finalPeekBody.trim().startsWith("{") && !finalPeekBody.trim().startsWith("[")))) {
            String snippet = "";
            if (finalPeekBody != null) {
                snippet = finalPeekBody.replaceAll("\\s+", " ").trim();
                if (snippet.length() > 80) snippet = snippet.substring(0, 80) + "...";
            }
            android.util.Log.e("QuizoraNet", "Server returned unexpected non-JSON response (" + finalContentType + "): " + snippet);
            throw new java.io.IOException("Server returned unexpected non-JSON response (" + (finalContentType != null ? finalContentType : "unknown") + "): " + snippet);
        }

        if (!response.isSuccessful()) {
            android.util.Log.e("QuizoraNet", "=== HTTP FAILURE " + response.code() + " ===");
            android.util.Log.e("QuizoraNet", "URL: " + request.url());
            android.util.Log.e("QuizoraNet", "Status: HTTP " + response.code() + " " + response.message());
            android.util.Log.e("QuizoraNet", "Content-Type: " + response.header("Content-Type"));
            try {
                okhttp3.ResponseBody peek = response.peekBody(1024 * 32);
                android.util.Log.e("QuizoraNet", "Response Body: " + peek.string());
            } catch (Exception e) {
                android.util.Log.e("QuizoraNet", "Could not peek response body: " + e.getMessage());
            }
        }

        if (response.code() == 401) {
            boolean isPinAction = path.contains("/auth/pin_") || path.contains("pin_verify.php");
            boolean hasPinErrorCode = finalPeekBody != null && (
                    finalPeekBody.contains("INVALID_PIN") ||
                    finalPeekBody.contains("PIN_REQUIRED") ||
                    finalPeekBody.contains("PIN_LOCKED") ||
                    finalPeekBody.contains("PIN_NOT_SET")
            );
            boolean isChangePasswordAction = path.contains("/auth/change_password.php") ||
                    (finalPeekBody != null && finalPeekBody.contains("INVALID_CURRENT_PASSWORD"));
            if (!isPinAction && !hasPinErrorCode && !isChangePasswordAction && !path.contains("/auth/login.php") && !path.contains("/auth/verify_otp.php")) {
                if (sessionManager != null && sessionManager.isLoggedIn()) {
                    if (sSessionExpiredTriggered.compareAndSet(false, true)) {
                        sessionManager.clearSession();
                        if (context != null) {
                            new Handler(Looper.getMainLooper()).post(() -> {
                                Toast.makeText(context, "Your session has expired. Please sign in again.", Toast.LENGTH_LONG).show();
                                Intent intent = new Intent(context, AuthActivity.class);
                                intent.putExtra(AuthActivity.EXTRA_ACCOUNT_STATUS, "SESSION_EXPIRED");
                                intent.putExtra(AuthActivity.EXTRA_STATUS_MESSAGE, "Your session has expired. Please sign in again.");
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                context.startActivity(intent);
                            });
                        }
                    }
                }
            }
        } else if (response.isSuccessful()) {
            sSessionExpiredTriggered.set(false);
        }

        return response;
    }

    private static String solveInfinityChallenge(String html) {
        try {
            // Find all variable = toNumbers("hex") assignments
            java.util.regex.Pattern pVar = java.util.regex.Pattern.compile("([a-zA-Z0-9_$]+)\\s*=\\s*toNumbers\\([\"']([0-9a-fA-F]+)[\"']\\)");
            java.util.regex.Matcher mVar = pVar.matcher(html);
            java.util.Map<String, String> varMap = new java.util.HashMap<>();
            java.util.List<String> hexList = new java.util.ArrayList<>();
            while (mVar.find()) {
                varMap.put(mVar.group(1), mVar.group(2));
                hexList.add(mVar.group(2));
            }

            String ctHex = null;
            String keyHex = null;
            String ivHex = null;

            // Pattern for slowAES.decrypt(ciphertext, 2, key, iv)
            java.util.regex.Pattern pDecrypt = java.util.regex.Pattern.compile("slowAES\\.decrypt\\s*\\(\\s*([a-zA-Z0-9_$]+)\\s*,\\s*2\\s*,\\s*([a-zA-Z0-9_$]+)\\s*,\\s*([a-zA-Z0-9_$]+)\\s*\\)");
            java.util.regex.Matcher mDecrypt = pDecrypt.matcher(html);
            if (mDecrypt.find()) {
                ctHex = varMap.get(mDecrypt.group(1));
                keyHex = varMap.get(mDecrypt.group(2));
                ivHex = varMap.get(mDecrypt.group(3));
            }

            // Fallback to variable names a, b, c
            if (keyHex == null || ivHex == null || ctHex == null) {
                keyHex = varMap.get("a");
                ivHex = varMap.get("b");
                ctHex = varMap.get("c");
            }

            // Fallback: if hexList has at least 3 hex values, key=0, iv=1, ct=2
            if ((keyHex == null || ivHex == null || ctHex == null) && hexList.size() >= 3) {
                keyHex = hexList.get(0);
                ivHex = hexList.get(1);
                ctHex = hexList.get(2);
            }

            if (keyHex != null && ivHex != null && ctHex != null) {
                byte[] key = hexToBytes(keyHex);
                byte[] iv = hexToBytes(ivHex);
                byte[] ct = hexToBytes(ctHex);

                javax.crypto.spec.SecretKeySpec keySpec = new javax.crypto.spec.SecretKeySpec(key, "AES");
                javax.crypto.spec.IvParameterSpec ivSpec = new javax.crypto.spec.IvParameterSpec(iv);
                javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/CBC/NoPadding");
                cipher.init(javax.crypto.Cipher.DECRYPT_MODE, keySpec, ivSpec);

                byte[] decrypted = cipher.doFinal(ct);
                return bytesToHex(decrypted);
            }
        } catch (Exception e) {
            android.util.Log.e("QuizoraNet", "Failed to solve InfinityFree challenge: " + e.getMessage(), e);
        }
        return null;
    }

    private static String extractRedirectUrl(String html, String currentUrl) {
        try {
            java.util.regex.Pattern pLoc = java.util.regex.Pattern.compile("location\\.href\\s*=\\s*[\"']([^\"']+)[\"']");
            java.util.regex.Matcher mLoc = pLoc.matcher(html);
            if (mLoc.find()) {
                String target = mLoc.group(1);
                if (target.startsWith("http://")) {
                    target = "https://" + target.substring(7);
                }
                if (target.startsWith("https://")) {
                    return target;
                } else if (target.startsWith("/")) {
                    okhttp3.HttpUrl parsed = okhttp3.HttpUrl.parse(currentUrl);
                    if (parsed != null) {
                        return "https://" + parsed.host() + (parsed.port() != 80 && parsed.port() != 443 ? ":" + parsed.port() : "") + target;
                    }
                } else if (target.startsWith("?")) {
                    int queryIdx = currentUrl.indexOf('?');
                    String base = queryIdx != -1 ? currentUrl.substring(0, queryIdx) : currentUrl;
                    return base + target;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }
}
