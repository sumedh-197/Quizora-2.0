import os
import re
import sys

def run_audit():
    php_files = []
    for root, _, files in os.walk("backend"):
        for f in files:
            if f.endswith(".php"):
                php_files.append(os.path.join(root, f))

    print(f"Auditing structure and includes of {len(php_files)} PHP files...")

    errors = []

    # 1. Check file headers
    for fp in php_files:
        with open(fp, "r", encoding="utf-8") as fh:
            code = fh.read()
        if not code.strip().startswith("<?php"):
            errors.append(f"{fp}: Missing <?php tag at start")

    # 2. Check require_once file paths
    for fp in php_files:
        file_dir = os.path.dirname(fp)
        with open(fp, "r", encoding="utf-8") as fh:
            lines = fh.readlines()
        for line_num, line in enumerate(lines, 1):
            m = re.search(r"require(?:_once)?\s+__DIR__\s*\.\s*['\"]([^'\"]+)['\"]", line)
            if m:
                rel_path = m.group(1)
                target = os.path.normpath(os.path.join(file_dir, rel_path.lstrip("/")))
                if not os.path.exists(target):
                    errors.append(f"{fp}:{line_num}: Missing required file -> {target}")

    # 3. Check transaction pairs
    for fp in php_files:
        with open(fp, "r", encoding="utf-8") as fh:
            code = fh.read()
        has_begin = "beginTransaction()" in code
        has_commit = "commit()" in code
        has_rollback = "rollBack()" in code
        if has_begin:
            if not has_commit:
                errors.append(f"{fp}: Has beginTransaction() but missing commit()")
            if not has_rollback:
                errors.append(f"{fp}: Has beginTransaction() but missing rollBack()")

    # 4. Check referenced helper classes exist
    expected_helpers = {
        'Response::': 'backend/helpers/response.php',
        'Validator::': 'backend/helpers/validator.php',
        'Database::': 'backend/config/database.php',
        'AuthMiddleware::': 'backend/middleware/auth_middleware.php',
        'RoleMiddleware::': 'backend/middleware/role_middleware.php',
        'ScoringEngine::': 'backend/helpers/scoring.php',
        'OtpService::': 'backend/helpers/otp_service.php',
        'ActivityLogger::': 'backend/helpers/activity_logger.php'
    }

    for helper_call, helper_file in expected_helpers.items():
        if not os.path.exists(helper_file):
            errors.append(f"Core helper missing: {helper_file}")

    print(f"Audit completed with {len(errors)} errors.")
    for err in errors:
        print("  ERROR:", err)

    if errors:
        return 1
    else:
        print("All PHP file headers, require_once paths, transactions, and core helpers are VALID!")
        return 0

if __name__ == '__main__':
    sys.exit(run_audit())
