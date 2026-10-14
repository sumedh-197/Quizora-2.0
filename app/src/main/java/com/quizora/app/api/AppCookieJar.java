package com.quizora.app.api;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;

public class AppCookieJar implements CookieJar {
    private static final String PREF_NAME = "quizora_cookie_store";
    private static final String KEY_TEST_COOKIE = "__test";

    private final SharedPreferences prefs;
    private final Map<String, List<Cookie>> cookieStore = new HashMap<>();

    public AppCookieJar(Context context) {
        this.prefs = context != null ? context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE) : null;
        loadPersistedTestCookie();
    }

    private void loadPersistedTestCookie() {
        if (prefs != null) {
            String testVal = prefs.getString(KEY_TEST_COOKIE, null);
            if (testVal != null && !testVal.isEmpty()) {
                setTestCookie("infinity-test.gt.tc", testVal);
            }
        }
    }

    public synchronized void setTestCookie(String host, String value) {
        if (value == null || value.isEmpty()) return;
        if (prefs != null) {
            prefs.edit().putString(KEY_TEST_COOKIE, value).apply();
        }
        Cookie cookie = new Cookie.Builder()
                .name("__test")
                .value(value)
                .domain(host)
                .path("/")
                .build();
        List<Cookie> cookies = cookieStore.get(host);
        if (cookies == null) {
            cookies = new ArrayList<>();
            cookieStore.put(host, cookies);
        } else {
            Iterator<Cookie> it = cookies.iterator();
            while (it.hasNext()) {
                if ("__test".equals(it.next().name())) {
                    it.remove();
                }
            }
        }
        cookies.add(cookie);
    }

    public synchronized String getTestCookie() {
        if (prefs != null) {
            String val = prefs.getString(KEY_TEST_COOKIE, null);
            if (val != null && !val.isEmpty()) {
                return val;
            }
        }
        for (List<Cookie> cookies : cookieStore.values()) {
            if (cookies != null) {
                for (Cookie c : cookies) {
                    if ("__test".equals(c.name()) && c.value() != null && !c.value().isEmpty()) {
                        return c.value();
                    }
                }
            }
        }
        return null;
    }

    @Override
    public synchronized void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
        if (cookies == null || cookies.isEmpty()) return;
        String host = url.host();
        List<Cookie> current = cookieStore.get(host);
        if (current == null) {
            current = new ArrayList<>();
            cookieStore.put(host, current);
        }
        for (Cookie newCookie : cookies) {
            Iterator<Cookie> it = current.iterator();
            while (it.hasNext()) {
                if (it.next().name().equals(newCookie.name())) {
                    it.remove();
                }
            }
            current.add(newCookie);
            if ("__test".equals(newCookie.name()) && prefs != null) {
                prefs.edit().putString(KEY_TEST_COOKIE, newCookie.value()).apply();
            }
        }
    }

    @Override
    public synchronized List<Cookie> loadForRequest(HttpUrl url) {
        String host = url.host();
        List<Cookie> list = cookieStore.get(host);
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        long now = System.currentTimeMillis();
        List<Cookie> valid = new ArrayList<>();
        Iterator<Cookie> it = list.iterator();
        while (it.hasNext()) {
            Cookie c = it.next();
            if (c.expiresAt() < now) {
                it.remove();
            } else if (c.matches(url)) {
                valid.add(c);
            }
        }
        return valid;
    }

    public synchronized void clear() {
        cookieStore.clear();
        if (prefs != null) {
            prefs.edit().clear().apply();
        }
    }
}
