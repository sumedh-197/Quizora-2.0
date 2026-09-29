import os
import re
import sys

schema_path = "backend/sql/schema.sql"
with open(schema_path, "r", encoding="utf-8") as fh:
    schema_sql = fh.read()

# Extract tables from schema
tables = {}
table_blocks = re.findall(r'CREATE TABLE\s+(?:IF NOT EXISTS\s+)?`?([a-zA-Z0-9_]+)`?\s*\((.*?)\)\s*ENGINE', schema_sql, re.DOTALL | re.IGNORECASE)

print(f"Parsed {len(table_blocks)} tables from {schema_path}:")
for tbl_name, tbl_body in table_blocks:
    columns = []
    for line in tbl_body.split("\n"):
        line = line.strip()
        col_match = re.match(r'`([a-zA-Z0-9_]+)`\s+([a-zA-Z0-9_()]+)', line)
        if col_match and not line.startswith("PRIMARY") and not line.startswith("KEY") and not line.startswith("UNIQUE") and not line.startswith("CONSTRAINT"):
            columns.append(col_match.group(1))
    tables[tbl_name] = columns
    print(f"  - {tbl_name}: {len(columns)} columns")

# Required tables checklist
required_tables = [
    'users',
    'classes',
    'user_sessions',
    'email_otps',
    'tests',
    'questions',
    'question_options',
    'test_questions',
    'test_assignments',
    'test_attempts',
    'attempt_answers',
    'student_groups',
    'student_group_members',
    'profile_change_requests',
    'class_upgrade_history',
    'notifications',
    'feedbacks',
    'activity_logs'
]

missing_tables = [t for t in required_tables if t not in tables]
if missing_tables:
    print(f"ERROR: Missing required tables in schema.sql: {missing_tables}")
    sys.exit(1)
else:
    print(f"All {len(required_tables)} required system tables are present in schema.sql.")

# Verify profile_change_requests schema matches API
pcr_cols = tables.get('profile_change_requests', [])
required_pcr_cols = ['id', 'user_id', 'requested_changes', 'reason', 'status', 'admin_remarks']
missing_pcr = [c for c in required_pcr_cols if c not in pcr_cols]
if missing_pcr:
    print(f"ERROR: profile_change_requests missing columns: {missing_pcr}")
    sys.exit(1)
else:
    print("profile_change_requests schema perfectly matches backend API contract.")

# Verify user_sessions schema
session_cols = tables.get('user_sessions', [])
required_session_cols = ['id', 'user_id', 'session_token_hash', 'device_info', 'ip_address', 'is_active', 'last_activity_at']
missing_sess = [c for c in required_session_cols if c not in session_cols]
if missing_sess:
    print(f"ERROR: user_sessions missing columns: {missing_sess}")
    sys.exit(1)
else:
    print("user_sessions schema matches backend API contract.")

# Verify email_otps schema
otp_cols = tables.get('email_otps', [])
required_otp_cols = ['id', 'email', 'otp_hash', 'purpose', 'is_used', 'attempt_count', 'expires_at']
missing_otp = [c for c in required_otp_cols if c not in otp_cols]
if missing_otp:
    print(f"ERROR: email_otps missing columns: {missing_otp}")
    sys.exit(1)
else:
    print("email_otps schema matches backend API contract.")

# Verify users schema for PIN and passwords
user_cols = tables.get('users', [])
required_user_cols = ['id', 'email', 'password_hash', 'pin_hash', 'role', 'status', 'approval_status']
missing_user = [c for c in required_user_cols if c not in user_cols]
if missing_user:
    print(f"ERROR: users missing columns: {missing_user}")
    sys.exit(1)
else:
    print("users table schema matches security PIN and authentication contracts.")

# Verify tests schema contains NO pass_marks or pass/fail
test_cols = tables.get('tests', [])
if 'pass_marks' in test_cols or 'passing_marks' in test_cols or 'is_passed' in test_cols:
    print("ERROR: tests table contains forbidden pass_marks / passing_marks column")
    sys.exit(1)
else:
    print("tests table adheres strictly to no-pass-fail constraint.")

print("Database verification PASSED successfully!")
