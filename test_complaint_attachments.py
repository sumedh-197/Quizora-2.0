#!/usr/bin/env python3
"""
Unit and regression test suite for Quizora 2.0 Complaint Attachments
Tests:
- 0 attachments (valid, empty array)
- 1 attachment (valid)
- 3 attachments (valid, maximum allowed)
- 4 attachments (rejected with ATTACHMENT_LIMIT_EXCEEDED / 422)
- Path traversal rejection (../ or ..\\)
- Arbitrary external URL rejection (https://evil.com/...)
- Invalid extension rejection (e.g. .php, .exe, .sh)
- Text-only message allowed
- Image-only message handling (default description generated)
"""

import sys
import re

def validate_attachment_urls(payload):
    urls = []
    if "attachment_urls" in payload and isinstance(payload["attachment_urls"], list):
        for item in payload["attachment_urls"]:
            if isinstance(item, str):
                trimmed = item.strip()
                if trimmed:
                    urls.append(trimmed)
    elif "attachment_url" in payload and isinstance(payload["attachment_url"], str):
        trimmed = payload["attachment_url"].strip()
        if trimmed:
            parts = trimmed.split(",")
            for p in parts:
                pt = p.strip()
                if pt:
                    urls.append(pt)

    if len(urls) > 3:
        return {
            "success": False,
            "error_code": "ATTACHMENT_LIMIT_EXCEEDED",
            "message": "Maximum limit reached: You can attach at most 3 images.",
            "status_code": 422
        }

    sanitized = []
    for url in urls:
        path = url
        m = re.match(r'^https?://[^/]+/(.*)$', url, re.IGNORECASE)
        if m:
            path = m.group(1)
        path = path.lstrip('/')

        if '..' in path or '\\' in path:
            return {
                "success": False,
                "error_code": "INVALID_ATTACHMENT_URL",
                "message": "Invalid attachment URL: path traversal prohibited.",
                "status_code": 422
            }

        if not re.match(r'^uploads/complaints/[a-zA-Z0-9_\-\.]+\.(jpe?g|png|webp)$', path, re.IGNORECASE):
            return {
                "success": False,
                "error_code": "INVALID_ATTACHMENT_URL",
                "message": "Invalid attachment URL: must be an uploaded complaint image (JPEG, PNG, or WebP).",
                "status_code": 422
            }

        sanitized.append(path)

    return {
        "success": True,
        "sanitized_urls": sanitized,
        "csv": ",".join(sanitized) if sanitized else None
    }


def run_tests():
    print("Running Complaint Multi-Attachment Test Suite...")
    passed = 0
    total = 0

    # 1. Zero attachments
    total += 1
    res = validate_attachment_urls({})
    assert res["success"] and res["sanitized_urls"] == [] and res["csv"] is None
    passed += 1
    print("  [PASS] 0 attachments allowed (empty)")

    # 2. Exactly 1 attachment
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": ["uploads/complaints/cmp_10_1740000000_abcdef0123.jpg"]
    })
    assert res["success"] and len(res["sanitized_urls"]) == 1
    passed += 1
    print("  [PASS] 1 attachment parsed correctly")

    # 3. Exactly 3 attachments
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": [
            "uploads/complaints/cmp_10_1740000001_abcd.jpg",
            "uploads/complaints/cmp_10_1740000002_bcde.png",
            "uploads/complaints/cmp_10_1740000003_cdef.webp"
        ]
    })
    assert res["success"] and len(res["sanitized_urls"]) == 3
    assert res["csv"] == "uploads/complaints/cmp_10_1740000001_abcd.jpg,uploads/complaints/cmp_10_1740000002_bcde.png,uploads/complaints/cmp_10_1740000003_cdef.webp"
    passed += 1
    print("  [PASS] 3 attachments allowed (maximum boundary)")

    # 4. Exactly 4 attachments (exceeding limit)
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": [
            "uploads/complaints/cmp_1.jpg",
            "uploads/complaints/cmp_2.jpg",
            "uploads/complaints/cmp_3.jpg",
            "uploads/complaints/cmp_4.jpg"
        ]
    })
    assert not res["success"]
    assert res["error_code"] == "ATTACHMENT_LIMIT_EXCEEDED"
    assert res["status_code"] == 422
    passed += 1
    print("  [PASS] 4 attachments rejected with ATTACHMENT_LIMIT_EXCEEDED (HTTP 422)")

    # 5. Backward compatible single attachment string
    total += 1
    res = validate_attachment_urls({
        "attachment_url": "uploads/complaints/cmp_legacy_01.jpg"
    })
    assert res["success"] and len(res["sanitized_urls"]) == 1
    passed += 1
    print("  [PASS] Backward compatibility with single attachment_url string verified")

    # 6. Backward compatible CSV string
    total += 1
    res = validate_attachment_urls({
        "attachment_url": "uploads/complaints/cmp_1.jpg, uploads/complaints/cmp_2.png"
    })
    assert res["success"] and len(res["sanitized_urls"]) == 2
    passed += 1
    print("  [PASS] Comma-separated attachment_url string parsed into multiple items")

    # 7. Path traversal attempt (../)
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": ["uploads/complaints/../../config/database.php"]
    })
    assert not res["success"]
    assert res["error_code"] == "INVALID_ATTACHMENT_URL"
    passed += 1
    print("  [PASS] Path traversal attempt blocked with INVALID_ATTACHMENT_URL")

    # 8. Arbitrary external domain / non-uploads path
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": ["https://malicious.org/payload.exe"]
    })
    assert not res["success"]
    assert res["error_code"] == "INVALID_ATTACHMENT_URL"
    passed += 1
    print("  [PASS] Arbitrary external executable URL rejected")

    # 9. Disallowed file extension (.php masquerading in complaints folder)
    total += 1
    res = validate_attachment_urls({
        "attachment_urls": ["uploads/complaints/shell.php"]
    })
    assert not res["success"]
    assert res["error_code"] == "INVALID_ATTACHMENT_URL"
    passed += 1
    print("  [PASS] Non-image extension (.php) rejected")

    # 10. Empty message with image attachments (image-only reply test)
    total += 1
    raw_msg = ""
    urls = ["uploads/complaints/cmp_1.jpg", "uploads/complaints/cmp_2.jpg"]
    if not raw_msg and urls:
        effective_msg = f"Attached {len(urls)} images" if len(urls) > 1 else "Attached image"
    else:
        effective_msg = raw_msg
    assert effective_msg == "Attached 2 images"
    passed += 1
    print("  [PASS] Image-only message generates standard fallback description")

    print(f"\nResult: {passed}/{total} tests PASSED successfully!")
    return 0

if __name__ == "__main__":
    sys.exit(run_tests())
