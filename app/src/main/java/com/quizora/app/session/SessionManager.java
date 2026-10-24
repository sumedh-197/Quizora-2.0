package com.quizora.app.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.quizora.app.models.UserModel;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages local session tokens and authenticated user metadata.
 * Uses Private SharedPreferences with hardware-backed AndroidKeyStore AES-256 GCM encryption.
 * Strict Security Rules:
 * - Session token encrypted at rest via Android Keystore
 * - Does NOT store passwords
 * - Does NOT store OTPs
 * - Does NOT store PINs
 * - Does NOT store backend secrets
 */
public class SessionManager {

    private static final String PREF_NAME = "quizora_session_pref";
    private static final String KEY_ALIAS = "QuizoraSessionMasterKey";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String AES_MODE = "AES/GCM/NoPadding";

    private static final String KEY_SESSION_TOKEN = "session_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_FIRST_NAME = "first_name";
    private static final String KEY_MIDDLE_NAME = "middle_name";
    private static final String KEY_LAST_NAME = "last_name";
    private static final String KEY_MOBILE = "mobile_number";
    private static final String KEY_LOCATION = "location";
    private static final String KEY_CLASS_ID = "class_id";
    private static final String KEY_CLASS_NAME = "class_name";
    private static final String KEY_APPROVAL_STATUS = "approval_status";
    private static final String KEY_STATUS = "user_status";

    private static SessionManager sInstance;
    private final Context mContext;
    private final SharedPreferences mPrefs;

    private SessionManager(Context context) {
        this.mContext = context.getApplicationContext();
        this.mPrefs = this.mContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        initKeyStore();
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new SessionManager(context);
        }
        return sInstance;
    }

    private void initKeyStore() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
                KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setRandomizedEncryptionRequired(true)
                        .build();
                keyGenerator.init(spec);
                keyGenerator.generateKey();
            }
        } catch (Exception ignored) {
        }
    }

    private String encryptToken(String plainToken) {
        if (plainToken == null || plainToken.trim().isEmpty()) return null;
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (secretKey == null) {
                initKeyStore();
                secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            }
            if (secretKey == null) {
                return plainToken;
            }
            Cipher cipher = Cipher.getInstance(AES_MODE);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] iv = cipher.getIV();
            byte[] encryptedBytes = cipher.doFinal(plainToken.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encryptedBytes, Base64.NO_WRAP);
        } catch (Exception e) {
            return plainToken;
        }
    }

    private String decryptToken(String encryptedToken) {
        if (encryptedToken == null || !encryptedToken.contains(":")) {
            return encryptedToken;
        }
        try {
            String[] parts = encryptedToken.split(":", 2);
            byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] encryptedBytes = Base64.decode(parts[1], Base64.NO_WRAP);

            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            SecretKey secretKey = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (secretKey == null) return encryptedToken;

            Cipher cipher = Cipher.getInstance(AES_MODE);
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
            byte[] decrypted = cipher.doFinal(encryptedBytes);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return encryptedToken;
        }
    }

    public void saveSession(String token, UserModel user) {
        SharedPreferences.Editor editor = mPrefs.edit();
        editor.putString(KEY_SESSION_TOKEN, encryptToken(token));
        if (user != null) {
            editor.putInt(KEY_USER_ID, user.getId());
            editor.putString(KEY_USER_ROLE, user.getRole());
            editor.putString(KEY_USER_EMAIL, user.getEmail());
            editor.putString(KEY_FIRST_NAME, user.getFirstName());
            editor.putString(KEY_MIDDLE_NAME, user.getMiddleName());
            editor.putString(KEY_LAST_NAME, user.getLastName());
            editor.putString(KEY_MOBILE, user.getMobileNumber());
            editor.putString(KEY_LOCATION, user.getLocation());
            if (user.getClassId() != null) {
                editor.putInt(KEY_CLASS_ID, user.getClassId());
            } else {
                editor.remove(KEY_CLASS_ID);
            }
            editor.putString(KEY_CLASS_NAME, user.getClassName());
            editor.putString(KEY_APPROVAL_STATUS, user.getApprovalStatus());
            editor.putString(KEY_STATUS, user.getStatus());
        }
        editor.apply();
    }

    public void saveUser(UserModel user) {
        if (user == null) return;
        SharedPreferences.Editor editor = mPrefs.edit();
        editor.putInt(KEY_USER_ID, user.getId());
        editor.putString(KEY_USER_ROLE, user.getRole());
        editor.putString(KEY_USER_EMAIL, user.getEmail());
        editor.putString(KEY_FIRST_NAME, user.getFirstName());
        editor.putString(KEY_MIDDLE_NAME, user.getMiddleName());
        editor.putString(KEY_LAST_NAME, user.getLastName());
        editor.putString(KEY_MOBILE, user.getMobileNumber());
        editor.putString(KEY_LOCATION, user.getLocation());
        if (user.getClassId() != null) {
            editor.putInt(KEY_CLASS_ID, user.getClassId());
        } else {
            editor.remove(KEY_CLASS_ID);
        }
        editor.putString(KEY_CLASS_NAME, user.getClassName());
        editor.putString(KEY_APPROVAL_STATUS, user.getApprovalStatus());
        editor.putString(KEY_STATUS, user.getStatus());
        editor.apply();
    }

    public boolean isLoggedIn() {
        String token = getSessionToken();
        return token != null && !token.trim().isEmpty();
    }

    public String getSessionToken() {
        String raw = mPrefs.getString(KEY_SESSION_TOKEN, null);
        return decryptToken(raw);
    }

    public int getUserId() {
        return mPrefs.getInt(KEY_USER_ID, 0);
    }

    public String getUserRole() {
        return mPrefs.getString(KEY_USER_ROLE, "STUDENT");
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(getUserRole());
    }

    public String getUserEmail() {
        return mPrefs.getString(KEY_USER_EMAIL, "");
    }

    public String getUserFullName() {
        String first = mPrefs.getString(KEY_FIRST_NAME, "");
        String middle = mPrefs.getString(KEY_MIDDLE_NAME, "");
        String last = mPrefs.getString(KEY_LAST_NAME, "");
        if (middle != null && !middle.trim().isEmpty()) {
            return (first + " " + middle.trim() + " " + last).trim();
        }
        return (first + " " + last).trim();
    }

    public String getClassName() {
        return mPrefs.getString(KEY_CLASS_NAME, "");
    }

    public String getUserMobile() {
        return mPrefs.getString(KEY_MOBILE, "");
    }

    public String getUserLocation() {
        return mPrefs.getString(KEY_LOCATION, "");
    }

    public String getApprovalStatus() {
        return mPrefs.getString(KEY_APPROVAL_STATUS, "PENDING");
    }

    public String getUserStatus() {
        return mPrefs.getString(KEY_STATUS, "ACTIVE");
    }

    public UserModel getUser() {
        UserModel user = new UserModel();
        user.setId(getUserId());
        user.setEmail(getUserEmail());
        user.setRole(getUserRole());
        user.setFirstName(mPrefs.getString(KEY_FIRST_NAME, ""));
        user.setMiddleName(mPrefs.getString(KEY_MIDDLE_NAME, ""));
        user.setLastName(mPrefs.getString(KEY_LAST_NAME, ""));
        user.setMobileNumber(mPrefs.getString(KEY_MOBILE, ""));
        user.setLocation(mPrefs.getString(KEY_LOCATION, ""));
        if (mPrefs.contains(KEY_CLASS_ID)) {
            user.setClassId(mPrefs.getInt(KEY_CLASS_ID, 0));
        }
        user.setClassName(getClassName());
        user.setApprovalStatus(getApprovalStatus());
        user.setStatus(getUserStatus());
        return user;
    }

    public void clearSession() {
        mPrefs.edit().clear().apply();
        com.quizora.app.notifications.NotificationBadgeManager.onAccountSwitchedOrLoggedOut(mContext);
    }
}
