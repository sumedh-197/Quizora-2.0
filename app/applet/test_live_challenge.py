import urllib.request
import re
import ssl
import subprocess

ctx = ssl.create_default_context()
ctx.check_hostname = False
ctx.verify_mode = ssl.CERT_NONE

req = urllib.request.Request("https://infinity-test.gt.tc/Quizora/backend/api/auth/login.php", headers={"User-Agent": "Quizora-Android/2.0.0"})
try:
    with urllib.request.urlopen(req, context=ctx) as resp:
        html = resp.read().decode("utf-8")
        print("Initial response length:", len(html))
        
        a = re.search(r'a=toNumbers\("([0-9a-fA-F]+)"\)', html).group(1)
        b = re.search(r'b=toNumbers\("([0-9a-fA-F]+)"\)', html).group(1)
        c = re.search(r'c=toNumbers\("([0-9a-fA-F]+)"\)', html).group(1)
        loc = re.search(r'location\.href="([^"]+)"', html).group(1)
        
        ct_bytes = bytes.fromhex(c)
        res = subprocess.run(["openssl", "enc", "-d", "-aes-128-cbc", "-K", a, "-iv", b, "-nopad"], input=ct_bytes, capture_output=True)
        dec = res.stdout.hex()
        print("Solved cookie:", dec)
        print("Redirect location:", loc)
        
        # Step 1: Follow location.href with GET and cookie
        req2 = urllib.request.Request(loc, headers={"User-Agent": "Quizora-Android/2.0.0", "Cookie": f"__test={dec}"})
        with urllib.request.urlopen(req2, context=ctx) as resp2:
            body2 = resp2.read().decode("utf-8")
            print("Step 1 (GET to loc) response code:", resp2.getcode())
            print("Step 1 Content-Type:", resp2.headers.get("Content-Type"))
            print("Step 1 body snippet:", body2[:200])
            
        # Step 2: Now do POST to /api/auth/login.php with Cookie
        req3 = urllib.request.Request(
            "https://infinity-test.gt.tc/Quizora/backend/api/auth/login.php",
            data=b'{"email":"admin@quizora.com","password":"admin123"}',
            headers={"User-Agent": "Quizora-Android/2.0.0", "Content-Type": "application/json", "Cookie": f"__test={dec}"}
        )
        try:
            with urllib.request.urlopen(req3, context=ctx) as resp3:
                body3 = resp3.read().decode("utf-8")
                print("Step 2 (POST to login.php) code:", resp3.getcode())
                print("Step 2 body:", body3)
        except urllib.error.HTTPError as e:
            print("Step 2 HTTP error:", e.code, e.read().decode("utf-8"))
except Exception as ex:
    print("Error:", ex)
