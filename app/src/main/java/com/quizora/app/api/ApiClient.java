package com.quizora.app.api;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.quizora.app.BuildConfig;
import com.quizora.app.session.SessionManager;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static Retrofit sRetrofit = null;
    private static ApiEndpoints sApiEndpoints = null;
    // PRODUCTION HOSTING: InfinityFree live backend endpoint
    public static final String DEFAULT_BASE_URL = "https://infinity-test.gt.tc/Quizora/backend/";
    private static String sCurrentBaseUrl = DEFAULT_BASE_URL;

    private static final TypeAdapter<Boolean> BOOLEAN_ADAPTER = new TypeAdapter<Boolean>() {
        @Override
        public void write(JsonWriter out, Boolean value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value);
            }
        }

        @Override
        public Boolean read(JsonReader in) throws IOException {
            JsonToken peek = in.peek();
            if (peek == JsonToken.NULL) {
                in.nextNull();
                return false;
            }
            if (peek == JsonToken.BOOLEAN) {
                return Boolean.valueOf(in.nextBoolean());
            }
            if (peek == JsonToken.NUMBER) {
                return Boolean.valueOf(in.nextInt() != 0);
            }
            if (peek == JsonToken.STRING) {
                String str = in.nextString().trim();
                return Boolean.valueOf("1".equals(str) || "true".equalsIgnoreCase(str));
            }
            in.skipValue();
            return false;
        }
    };

    private static final TypeAdapter<Integer> INTEGER_ADAPTER = new TypeAdapter<Integer>() {
        @Override
        public void write(JsonWriter out, Integer value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value);
            }
        }

        @Override
        public Integer read(JsonReader jsonReader) throws IOException {
            JsonToken peek = jsonReader.peek();
            int i = 0;
            if (peek == JsonToken.NULL) {
                jsonReader.nextNull();
                return i;
            }
            if (peek == JsonToken.NUMBER) {
                return Integer.valueOf(jsonReader.nextInt());
            }
            if (peek == JsonToken.BOOLEAN) {
                return Integer.valueOf(jsonReader.nextBoolean() ? 1 : 0);
            }
            if (peek == JsonToken.STRING) {
                String trim = jsonReader.nextString().trim();
                if ("true".equalsIgnoreCase(trim)) {
                    return 1;
                }
                if ("false".equalsIgnoreCase(trim)) {
                    return i;
                }
                try {
                    return Integer.valueOf(Integer.parseInt(trim));
                } catch (NumberFormatException e) {
                    return i;
                }
            }
            jsonReader.skipValue();
            return i;
        }
    };

    public static synchronized void setBaseUrl(String newUrl) {
        synchronized (ApiClient.class) {
            if (newUrl != null) {
                if (!newUrl.endsWith("/")) {
                    newUrl = newUrl + "/";
                }
            }
            sCurrentBaseUrl = newUrl;
            sRetrofit = null;
            sApiEndpoints = null;
        }
    }

    public static synchronized String getBaseUrl() {
        String str;
        synchronized (ApiClient.class) {
            str = sCurrentBaseUrl;
        }
        return str;
    }

    public static synchronized ApiEndpoints getEndpoints(Context context) {
        ApiEndpoints apiEndpoints;
        synchronized (ApiClient.class) {
            if (sApiEndpoints == null) {
                Retrofit retrofit = getRetrofit(context);
                sApiEndpoints = (ApiEndpoints) retrofit.create(ApiEndpoints.class);
            }
            apiEndpoints = sApiEndpoints;
        }
        return apiEndpoints;
    }

    private static OkHttpClient sOkHttpClient = null;

    public static synchronized OkHttpClient getOkHttpClient(Context context) {
        synchronized (ApiClient.class) {
            if (sOkHttpClient == null) {
                getRetrofit(context);
            }
            return sOkHttpClient;
        }
    }

    public static synchronized Retrofit getRetrofit(Context context) {
        Retrofit retrofit;
        synchronized (ApiClient.class) {
            if (sRetrofit == null) {
                SessionManager sessionManager = SessionManager.getInstance(context);
                AppCookieJar cookieJar = new AppCookieJar(context);
                OkHttpClient.Builder okBuilder = new OkHttpClient.Builder()
                        .connectTimeout(30L, TimeUnit.SECONDS)
                        .readTimeout(30L, TimeUnit.SECONDS)
                        .writeTimeout(30L, TimeUnit.SECONDS)
                        .followRedirects(true)
                        .followSslRedirects(true)
                        .cookieJar(cookieJar)
                        .addInterceptor(new AuthInterceptor(context, sessionManager, cookieJar));
                if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
                    logging.redactHeader("Authorization");
                    okBuilder.addInterceptor(logging);
                }
                sOkHttpClient = okBuilder.build();
                Gson gson = new GsonBuilder()
                        .registerTypeAdapter(Boolean.TYPE, BOOLEAN_ADAPTER)
                        .registerTypeAdapter(Boolean.class, BOOLEAN_ADAPTER)
                        .registerTypeAdapter(Integer.TYPE, INTEGER_ADAPTER)
                        .registerTypeAdapter(Integer.class, INTEGER_ADAPTER)
                        .setDateFormat("yyyy-MM-dd HH:mm:ss")
                        .setLenient()
                        .create();
                sRetrofit = new Retrofit.Builder()
                        .baseUrl(sCurrentBaseUrl)
                        .client(sOkHttpClient)
                        .addConverterFactory(GsonConverterFactory.create(gson))
                        .build();
            }
            retrofit = sRetrofit;
        }
        return retrofit;
    }
}
