import re

file_path = "app/src/main/java/com/quizsystem/app/repository/AdminRepository.java"
with open(file_path, "r", encoding="utf-8") as f:
    content = f.read()

helper = """    private String sanitizeNetworkError(Throwable t, String defaultFallback) {
        if (t != null && t.getMessage() != null) {
            android.util.Log.e("AdminRepository", "Network failure: " + t.getMessage(), t);
        }
        return "Unable to connect. Please verify that the server is online and your connection is active, then try again.";
    }

"""

if "sanitizeNetworkError" not in content:
    content = content.replace("    private <T> void parseError", helper + "    private <T> void parseError")

pattern = re.compile(r'callback\.onError\("NETWORK_ERROR",\s*t\.getMessage\(\)\s*!=\s*null\s*\?\s*t\.getMessage\(\)\s*:\s*("[^"]+")\);')
new_content = pattern.sub(r'callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, \1));', content)

with open(file_path, "w", encoding="utf-8") as f:
    f.write(new_content)

print("Updated AdminRepository successfully!")
