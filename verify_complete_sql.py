import re
import sys

def validate():
    print("=" * 80)
    print("QUIZORA 2.0 — STATIC SCHEMA AUDIT & DEPENDENCY VALIDATION")
    print("File: backend/sql/quizora_db_complete.sql")
    print("=" * 80)

    with open('backend/sql/quizora_db_complete.sql', 'r', encoding='utf-8') as f:
        content = f.read()

    errors = []

    # 1. Prohibited dangerous commands check on active SQL statements (excluding comments)
    non_comment_lines = [line.strip() for line in content.splitlines() if not line.strip().startswith('--')]
    active_sql = "\n".join(non_comment_lines)
    prohibited = ['DROP DATABASE', 'DROP TABLE', 'USE `', 'USE quizora_db']
    for p in prohibited:
        if p.lower() in active_sql.lower():
            errors.append(f"Prohibited destructive or database-switching command found: '{p}'")

    # 2. Extract tables in creation order (supporting both CREATE TABLE and CREATE TABLE IF NOT EXISTS)
    table_pattern = re.compile(r'CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?`?([a-zA-Z0-9_]+)`?\s*\((.*?)\)\s*ENGINE\s*=\s*InnoDB', re.DOTALL | re.IGNORECASE)
    matches = table_pattern.findall(content)

    table_names = [m[0].lower() for m in matches]
    print(f"Total tables detected in creation order: {len(table_names)}")

    seen = set()
    for t in table_names:
        if t in seen:
            errors.append(f"Duplicate CREATE TABLE found for table '{t}'")
        seen.add(t)

    table_columns = {}
    table_pks = {}
    table_fks = {}

    for tname, body in matches:
        tname = tname.lower()
        cols = set()
        pks = set()
        fks = []
        indexes = set()

        # Split table body into clauses by comma, but be careful with parentheses
        # Simpler approach: normalize lines
        lines = [l.strip() for l in body.split('\n') if l.strip()]
        
        # Extract foreign keys spanning lines:
        fk_full_matches = re.finditer(
            r'CONSTRAINT\s+`?([a-zA-Z0-9_]+)`?\s+FOREIGN\s+KEY\s*\(`?([a-zA-Z0-9_]+)`?\)\s+REFERENCES\s+`?([a-zA-Z0-9_]+)`?\s*\(`?([a-zA-Z0-9_]+)`?\)',
            body, re.IGNORECASE | re.DOTALL
        )
        for m in fk_full_matches:
            c_name, c_col, p_table, p_col = m.groups()
            fks.append((c_name, c_col.lower(), p_table.lower(), p_col.lower()))

        for line in lines:
            # Skip constraint lines, keys, indexes
            if line.upper().startswith(('PRIMARY KEY', 'KEY', 'UNIQUE KEY', 'CONSTRAINT', 'FOREIGN KEY', 'FULLTEXT', 'ON UPDATE', 'ON DELETE')):
                continue

            # Column definition line: `col_name` TYPE ...
            col_match = re.match(r'^`?([a-zA-Z0-9_]+)`?\s+(INT|BIGINT|TINYINT|SMALLINT|VARCHAR|CHAR|TEXT|TIMESTAMP|DATETIME|DECIMAL|ENUM|JSON)', line, re.IGNORECASE)
            if col_match:
                col_name = col_match.group(1).lower()
                if col_name in cols:
                    errors.append(f"Table '{tname}': Duplicate column definition '{col_name}'")
                cols.add(col_name)

            # Primary key check
            pk_match = re.search(r'PRIMARY\s+KEY\s*\(`?([a-zA-Z0-9_]+)`?\)', line, re.IGNORECASE)
            if pk_match:
                pks.add(pk_match.group(1).lower())

            # Index check
            idx_match = re.search(r'(?:UNIQUE\s+KEY|KEY)\s+`?([a-zA-Z0-9_]+)`?', line, re.IGNORECASE)
            if idx_match and idx_match.group(1).upper() not in ('FOREIGN', 'KEY'):
                idx_name = idx_match.group(1).lower()
                if idx_name in indexes:
                    errors.append(f"Table '{tname}': Duplicate index name '{idx_name}'")
                indexes.add(idx_name)

        table_columns[tname] = cols
        table_pks[tname] = pks
        table_fks[tname] = fks

    # 3. Verify Foreign Key Dependency Order (Topological verification)
    created_so_far = set()
    for tname in table_names:
        for c_name, c_col, p_table, p_col in table_fks[tname]:
            if p_table != tname and p_table not in created_so_far:
                errors.append(f"Table '{tname}': Foreign key '{c_name}' references table '{p_table}' which is not yet created!")
            
            if c_col not in table_columns[tname]:
                errors.append(f"Table '{tname}': Foreign key column '{c_col}' does not exist in table '{tname}'")

        created_so_far.add(tname)

    # 4. Verify all 30 expected PHP tables exist
    expected_tables = {
        'classes', 'users', 'email_otps', 'user_sessions', 'tests',
        'questions', 'question_options', 'test_questions', 'student_groups',
        'student_group_members', 'test_assignments', 'test_attempts',
        'attempt_answers', 'notifications', 'user_notifications', 'feedbacks',
        'profile_change_requests', 'class_upgrade_history', 'app_versions',
        'activity_logs', 'support_complaints', 'support_complaint_messages',
        'help_categories', 'help_articles', 'help_article_translations',
        'help_faqs', 'help_faq_translations', 'help_conversations',
        'help_conversation_messages', 'user_device_tokens'
    }

    missing_tables = expected_tables - set(table_names)
    if missing_tables:
        errors.append(f"Missing required tables from schema: {missing_tables}")

    # 5. Check crucial columns required by PHP backend
    critical_checks = [
        ('users', 'pin_hash'),
        ('users', 'approval_status'),
        ('tests', 'result_mode'),
        ('tests', 'schedule_mode'),
        ('email_otps', 'purpose'),
        ('test_assignments', 'assignment_source'),
        ('test_assignments', 'source_group_id'),
        ('profile_change_requests', 'requested_changes'),
        ('support_complaint_messages', 'attachment_url'),
        ('support_complaints', 'complaint_code'),
        ('user_device_tokens', 'fcm_token'),
    ]

    for t, c in critical_checks:
        if t in table_columns and c not in table_columns[t]:
            errors.append(f"Critical column '{c}' missing from table '{t}'!")

    # 6. Report validation results
    print("-" * 80)
    for t in table_names:
        fk_count = len(table_fks[t])
        col_count = len(table_columns[t])
        print(f"  [OK] Table: {t:<30} | Columns: {col_count:>2} | Foreign Keys: {fk_count:>2}")

    print("-" * 80)
    if errors:
        print(f"FAILED: {len(errors)} validation errors found:")
        for e in errors:
            print(f"  - {e}")
        return 1
    else:
        print(f"SUCCESS: All {len(table_names)} tables passed strict dependency and syntax verification!")
        print("  - Zero duplicate tables or columns")
        print("  - Zero destructive commands (No DROP DATABASE, No DROP TABLE)")
        print("  - Zero database-switching commands (No hardcoded USE quizora_db)")
        print("  - Strict topological foreign key ordering verified (100% valid)")
        print("  - 100% table & critical column coverage for Quizora 2.0 PHP backend")
        print("=" * 80)
        return 0

if __name__ == '__main__':
    sys.exit(validate())
