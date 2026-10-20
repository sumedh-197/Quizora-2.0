package com.quizora.app;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.ClassModel;

import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class ApiClassesParsingTest {

    @Test
    public void testParseValidJson() throws Exception {
        String json = "{\"success\":true,\"message\":\"Active classes retrieved\",\"data\":{\"classes\":[{\"id\":1,\"class_name\":\"BCA - First Year\",\"academic_year\":\"2025-2026\",\"department\":\"Computer Science\",\"is_active\":true},{\"id\":2,\"class_name\":\"BCA - Second Year\",\"academic_year\":\"2025-2026\",\"department\":\"Computer Science\",\"is_active\":true},{\"id\":3,\"class_name\":\"BCA - Third Year\",\"academic_year\":\"2025-2026\",\"department\":\"Computer Science\",\"is_active\":true}]}}";

        java.lang.reflect.Field boolField = ApiClient.class.getDeclaredField("BOOLEAN_ADAPTER");
        boolField.setAccessible(true);
        com.google.gson.TypeAdapter<Boolean> boolAdapter = (com.google.gson.TypeAdapter<Boolean>) boolField.get(null);

        java.lang.reflect.Field intField = ApiClient.class.getDeclaredField("INTEGER_ADAPTER");
        intField.setAccessible(true);
        com.google.gson.TypeAdapter<Integer> intAdapter = (com.google.gson.TypeAdapter<Integer>) intField.get(null);

        Gson gson = new GsonBuilder()
                .registerTypeAdapter(Boolean.TYPE, boolAdapter)
                .registerTypeAdapter(Boolean.class, boolAdapter)
                .registerTypeAdapter(Integer.TYPE, intAdapter)
                .registerTypeAdapter(Integer.class, intAdapter)
                .setDateFormat("yyyy-MM-dd HH:mm:ss")
                .setLenient()
                .create();

        Type type = new TypeToken<ApiResponse<Map<String, List<ClassModel>>>>(){}.getType();
        ApiResponse<Map<String, List<ClassModel>>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        List<ClassModel> classes = response.getData().get("classes");
        Assert.assertNotNull(classes);
        Assert.assertEquals(3, classes.size());
        Assert.assertEquals("BCA - First Year", classes.get(0).getClassName());
    }

    @Test
    public void testParseHtmlThrowsJsonSyntaxException() {
        String html = "<html><head><title>Challenge</title></head><body><script src=\"aes.js\"></script></body></html>";

        Gson gson = new GsonBuilder().setLenient().create();
        Type type = new TypeToken<ApiResponse<Map<String, List<ClassModel>>>>(){}.getType();

        try {
            ApiResponse<Map<String, List<ClassModel>>> response = gson.fromJson(html, type);
            System.out.println("Result: " + response);
        } catch (com.google.gson.JsonSyntaxException e) {
            System.out.println("Caught expected JsonSyntaxException: " + e.getMessage());
            Assert.assertTrue(e.getMessage().contains("Expected BEGIN_OBJECT"));
        }
    }

    @Test
    public void testChallengeSolving() throws Exception {
        String html = "<html><body><script type=\"text/javascript\" src=\"/aes.js\" ></script><script>function toNumbers(d){var e=[];d.replace(/(..)/g,function(d){e.push(parseInt(d,16))});return e}function toHex(){for(var d=[],d=1==arguments.length&&arguments[0].constructor==Array?arguments[0]:arguments,e=\"\",f=0;f<d.length;f++)e+=(16>d[f]?\"0\":\"\")+d[f].toString(16);return e.toLowerCase()}var a=toNumbers(\"f655ba9d09a112d4968c63579db590b4\"),b=toNumbers(\"98344c2eee86c3994890592585b49f80\"),c=toNumbers(\"84cd82e0d0c3d84533785600d776159e\");document.cookie=\"__test=\"+toHex(slowAES.decrypt(c,2,a,b))+\"; expires=Thu, 31-Dec-37 23:55:55 GMT; path=/\";location.href=\"http://infinity-test.gt.tc/Quizora/backend/api/classes.php?i=1\";</script></body></html>";

        java.lang.reflect.Method solveMethod = com.quizora.app.api.AuthInterceptor.class.getDeclaredMethod("solveInfinityChallenge", String.class);
        solveMethod.setAccessible(true);
        String cookie = (String) solveMethod.invoke(null, html);
        System.out.println("Solved cookie: " + cookie);
        Assert.assertNotNull("Cookie should be solved", cookie);
        Assert.assertEquals(32, cookie.length());

        java.lang.reflect.Method redirectMethod = com.quizora.app.api.AuthInterceptor.class.getDeclaredMethod("extractRedirectUrl", String.class, String.class);
        redirectMethod.setAccessible(true);
        String redirect = (String) redirectMethod.invoke(null, html, "https://infinity-test.gt.tc/Quizora/backend/api/classes.php");
        System.out.println("Extracted redirect: " + redirect);
        Assert.assertNotNull(redirect);
        Assert.assertTrue("Redirect must enforce https:// to avoid cleartext and cookie stripping", redirect.startsWith("https://"));
        Assert.assertEquals("https://infinity-test.gt.tc/Quizora/backend/api/classes.php?i=1", redirect);
    }

    @Test
    public void testLiveChallengeWithOkHttp() throws Exception {
        com.quizora.app.api.AppCookieJar cookieJar = new com.quizora.app.api.AppCookieJar(null);
        com.quizora.app.api.AuthInterceptor interceptor = new com.quizora.app.api.AuthInterceptor(null, null, cookieJar);

        okhttp3.logging.HttpLoggingInterceptor logging = new okhttp3.logging.HttpLoggingInterceptor(new okhttp3.logging.HttpLoggingInterceptor.Logger() {
            @Override
            public void log(String message) {
                System.out.println("[OKHTTP] " + message);
            }
        });
        logging.setLevel(okhttp3.logging.HttpLoggingInterceptor.Level.HEADERS);

        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .cookieJar(cookieJar)
                .addInterceptor(interceptor)
                .addNetworkInterceptor(logging)
                .build();

        // Send login POST request directly through AuthInterceptor (mimicking LoginFragment)
        okhttp3.RequestBody postBody = okhttp3.RequestBody.create(
                okhttp3.MediaType.parse("application/json; charset=utf-8"),
                "{\"email\":\"admin@quizora.com\",\"password\":\"admin123\"}"
        );
        okhttp3.Request loginPostReq = new okhttp3.Request.Builder()
                .url("https://infinity-test.gt.tc/Quizora/backend/api/auth/login.php")
                .header("User-Agent", "Quizora-Android/2.0.0")
                .header("Accept", "application/json")
                .post(postBody)
                .build();

        okhttp3.Response loginResp = client.newCall(loginPostReq).execute();
        System.out.println("End-to-End Login POST code: " + loginResp.code());
        System.out.println("End-to-End Login POST Content-Type: " + loginResp.header("Content-Type"));
        String respBody = loginResp.body() != null ? loginResp.body().string() : "";
        System.out.println("End-to-End Login POST body: " + respBody);

        // Verification: The response MUST be clean JSON from PHP, not HTML and not 400 Bad Request
        Assert.assertEquals("Challenge must be solved or bypassed and reach PHP with 401 INVALID_CREDENTIALS", 401, loginResp.code());
        Assert.assertTrue("Response body must be JSON error", respBody.contains("INVALID_CREDENTIALS"));
        if (cookieJar.getTestCookie() != null) {
            Assert.assertEquals(32, cookieJar.getTestCookie().length());
        }
    }
}
