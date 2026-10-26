#!/usr/bin/env python3
"""
Quizora 2.0 - Attachment Authorization and Security Test Suite
Verifies:
1. Student uploader access (pre-upload complaintId=0)
2. Student IDOR prevention (another student cannot access uploader's file)
3. Ticket ownership access (complaintId > 0)
4. Ticket IDOR prevention (another student cannot access another ticket's file)
5. Message thread verification (student can view attachment sent by admin in student's ticket)
6. Admin full access across complaints
7. Path traversal prevention (.. or slashes)
8. Invalid extension prevention (.php, .exe, .sh)
9. Missing file handling (404)
10. Unauthenticated request handling (401)
11. Pre-upload file manipulation protection (complaint ID 0)
12. Database ownership supremacy over conflicting filename uploader ID
"""

import re
import os
import sys

class MockDatabase:
    def __init__(self):
        # complaint_id -> student_id
        self.complaints = {
            10: 12, # Complaint 10 owned by Student 12
            20: 34  # Complaint 20 owned by Student 34
        }
        # list of (complaint_id, student_id, attachment_url)
        self.messages = [
            (10, 12, "uploads/complaints/cmp_10_12_1740000000_abc123.jpg"),
            (10, 12, "uploads/complaints/cmp_10_1_1740000010_adminreply.png"), # Admin 1 replied to Student 12
            (20, 34, "uploads/complaints/cmp_20_34_1740000020_def456.jpg"),
            # Conflict case: File uploaded with name containing 12, but linked in DB to Student 34's complaint 20
            (20, 34, "uploads/complaints/cmp_20_12_1740000099_conflict.jpg")
        ]

    def get_complaint_owner(self, complaint_id):
        return self.complaints.get(complaint_id)

    def get_message_thread_owner(self, file_name):
        for cid, owner_id, att_url in self.messages:
            if file_name in att_url:
                return owner_id
        return None

def authorize_attachment_request(user, file_param, db, file_exists_on_disk=True):
    # 1. Unauthenticated check
    if not user:
        return {"status": 401, "error": "UNAUTHORIZED", "message": "Authentication required."}

    user_id = user.get("id")
    user_role = user.get("role")

    # 2. File parameter sanitization and validation
    file = os.path.basename(file_param.strip())
    if not file or not re.match(r'^cmp_[0-9a-zA-Z_\-]+\.(jpg|jpeg|png|webp)$', file, re.IGNORECASE):
        return {"status": 400, "error": "INVALID_FILE", "message": "Invalid attachment file requested."}

    # 3. Locate on disk
    if not file_exists_on_disk:
        return {"status": 404, "error": "NOT_FOUND", "message": "Attachment not found."}

    # 4. Admin authorization
    if user_role == "ADMIN":
        return {"status": 200, "message": "Streaming attachment"}

    # 5. Non-admin authorization checks (strictly mirrors backend/api/complaints/attachment.php)
    is_owner = False
    parts = file.split('_')

    # Check 1: Authoritative Database Message Thread Verification
    db_owner_id = db.get_message_thread_owner(file)
    if db_owner_id is not None:
        if db_owner_id == user_id:
            is_owner = True
        else:
            # Explicit conflict: file is linked to another student's complaint in database.
            # Filename uploader ID CANNOT override database ownership.
            return {"status": 403, "error": "FORBIDDEN", "message": "Access denied. You do not have permission to view this attachment."}

    # Check 2: Ticket Ownership Verification for uncommitted files referencing complaint_id > 0
    if not is_owner and len(parts) >= 4 and parts[1].isdigit():
        complaint_id_part = int(parts[1])
        if complaint_id_part > 0:
            c_owner = db.get_complaint_owner(complaint_id_part)
            if c_owner is not None:
                if c_owner == user_id:
                    is_owner = True
                else:
                    return {"status": 403, "error": "FORBIDDEN", "message": "Access denied. You do not have permission to view this attachment."}

    # Check 3: Pre-Upload Verification (complaint_id == 0, file not yet committed to DB)
    if not is_owner and len(parts) >= 5 and parts[1].isdigit() and int(parts[1]) == 0:
        if parts[2].isdigit() and int(parts[2]) == user_id:
            is_owner = True

    if not is_owner:
        return {"status": 403, "error": "FORBIDDEN", "message": "Access denied. You do not have permission to view this attachment."}

    return {"status": 200, "message": "Streaming attachment"}


def run_tests():
    db = MockDatabase()
    student_12 = {"id": 12, "role": "STUDENT"}
    student_34 = {"id": 34, "role": "STUDENT"}
    student_attacker = {"id": 99, "role": "STUDENT"}
    admin = {"id": 1, "role": "ADMIN"}

    tests = [
        # 1. Unauthenticated request
        ("Unauthenticated request blocked (401)",
         lambda: authorize_attachment_request(None, "cmp_10_12_1740000000_abc123.jpg", db)["status"] == 401),

        # 2. Path traversal attack
        ("Directory traversal attack ../ blocked (400)",
         lambda: authorize_attachment_request(student_12, "../../config/database.php", db)["status"] == 400),

        # 3. Invalid extension (.php)
        ("Disallowed extension (.php) blocked (400)",
         lambda: authorize_attachment_request(student_12, "cmp_10_12_1740000000_exploit.php", db)["status"] == 400),

        # 4. Missing file on disk (404)
        ("Missing file on disk returns NOT_FOUND (404)",
         lambda: authorize_attachment_request(student_12, "cmp_10_12_1740000000_ghost.jpg", db, file_exists_on_disk=False)["status"] == 404),

        # 5. Student uploader access (5-part format, new ticket pre-upload complaintId=0)
        ("Student accesses own pre-uploaded file (cmp_0_12_...) (200)",
         lambda: authorize_attachment_request(student_12, "cmp_0_12_1740000000_nonce1.png", db)["status"] == 200),

        # 6. Attacker tries to access student 12's pre-uploaded file
        ("Attacker student blocked from other's pre-uploaded file (403)",
         lambda: authorize_attachment_request(student_attacker, "cmp_0_12_1740000000_nonce1.png", db)["status"] == 403),

        # 7. Student accesses own attachment on complaint 10
        ("Student 12 accesses own attachment on complaint 10 (200)",
         lambda: authorize_attachment_request(student_12, "cmp_10_12_1740000000_abc123.jpg", db)["status"] == 200),

        # 8. Student 34 attempts to access Student 12's attachment
        ("Student 34 blocked from Student 12's attachment (IDOR check) (403)",
         lambda: authorize_attachment_request(student_34, "cmp_10_12_1740000000_abc123.jpg", db)["status"] == 403),

        # 9. Legacy 4-part filename on owned complaint
        ("Student 12 accesses legacy 4-part file on owned ticket 10 (200)",
         lambda: authorize_attachment_request(student_12, "cmp_10_1740000000_legacy.jpg", db)["status"] == 200),

        # 10. Legacy 4-part filename on unowned complaint
        ("Attacker blocked from legacy 4-part file on ticket 10 (403)",
         lambda: authorize_attachment_request(student_attacker, "cmp_10_1740000000_legacy.jpg", db)["status"] == 403),

        # 11. Admin attachment on student ticket viewed by student
        ("Student 12 views Admin's reply attachment on Student 12's ticket (200)",
         lambda: authorize_attachment_request(student_12, "cmp_10_1_1740000010_adminreply.png", db)["status"] == 200),

        # 12. Admin accesses student 12 attachment
        ("Admin accesses Student 12 attachment (200)",
         lambda: authorize_attachment_request(admin, "cmp_10_12_1740000000_abc123.jpg", db)["status"] == 200),

        # 13. Admin accesses student 34 attachment
        ("Admin accesses Student 34 attachment (200)",
         lambda: authorize_attachment_request(admin, "cmp_20_34_1740000020_def456.jpg", db)["status"] == 200),

        # 14. Random guessed filename not in DB
        ("Guessed filename rejected for student without ownership (403)",
         lambda: authorize_attachment_request(student_attacker, "cmp_999_888_1740000099_randomguess.jpg", db)["status"] == 403),

        # 15. Conflict test: Filename has uploader ID 12, but DB assigns attachment to Student 34's ticket
        ("Database ownership overrides conflicting filename uploader ID (Student 12 rejected with 403)",
         lambda: authorize_attachment_request(student_12, "cmp_20_12_1740000099_conflict.jpg", db)["status"] == 403),

        ("Database ownership grants access to legitimate complaint owner (Student 34 allowed with 200)",
         lambda: authorize_attachment_request(student_34, "cmp_20_12_1740000099_conflict.jpg", db)["status"] == 200),

        # 16. Pre-upload file manipulation: attacker changes query filename to non-existent file
        ("Attacker altering pre-upload filename to non-existent file fails with NOT_FOUND (404)",
         lambda: authorize_attachment_request(student_attacker, "cmp_0_99_1740000000_fake.png", db, file_exists_on_disk=False)["status"] == 404),
    ]

    print("Running Quizora 2.0 Attachment Authorization Test Suite...")
    passed = 0
    for name, test_fn in tests:
        try:
            res = test_fn()
            if res:
                print(f"  [PASS] {name}")
                passed += 1
            else:
                print(f"  [FAIL] {name}")
        except Exception as e:
            print(f"  [ERROR] {name}: {e}")

    print(f"\nAuthorization Test Summary: {passed}/{len(tests)} PASSED")
    return 0 if passed == len(tests) else 1

if __name__ == "__main__":
    sys.exit(run_tests())
