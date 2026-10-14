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
        
        # Test A: What if we POST directly to loc (with ?i=1)?
        req_post_i1 = urllib.request.Request(
            loc,
            data=b'{"email":"admin@quizora.com","password":"admin123"}',
            headers={"User-Agent": "Quizora-Android/2.0.0", "Content-Type": "application/json", "Cookie": f"__test={dec}"}
        )
        try:
            with urllib.request.urlopen(req_post_i1, context=ctx) as r:
                print("Test A (POST to loc) code:", r.getcode(), "body:", r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            print("Test A (POST to loc) HTTP error:", e.code, e.read().decode("utf-8"))
            
        # Test B: Follow location.href with GET (swallowing 405 if it reaches PHP)
        try:
            req_get = urllib.request.Request(loc, headers={"User-Agent": "Quizora-Android/2.0.0", "Cookie": f"__test={dec}"})
            with urllib.request.urlopen(req_get, context=ctx) as r:
                print("Test B (GET to loc) code:", r.getcode(), "body:", r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            print("Test B (GET to loc) HTTP code:", e.code, "body:", e.read().decode("utf-8"))
            
        # Test C: Now do clean POST to /api/auth/login.php with Cookie
        req_clean_post = urllib.request.Request(
            "https://infinity-test.gt.tc/Quizora/backend/api/auth/login.php",
            data=b'{"email":"admin@quizora.com","password":"admin123"}',
            headers={"User-Agent": "Quizora-Android/2.0.0", "Content-Type": "application/json", "Cookie": f"__test={dec}"}
        )
        try:
            with urllib.request.urlopen(req_clean_post, context=ctx) as r:
                print("Test C (Clean POST) code:", r.getcode(), "body:", r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            print("Test C (Clean POST) HTTP code:", e.code, "body:", e.read().decode("utf-8"))
            
except Exception as ex:
    print("Top level error:", ex)
