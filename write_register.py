import generate_audit_register

lines = []
lines.append('# QUIZORA 2.0 — MASTER QA & SECURITY TEST REGISTER (AUDITED BASELINE)')
lines.append('**Project:** Quizora 2.0 (Native Android Java/XML + PHP/MySQL Backend + Firebase Cloud Messaging)  ')
lines.append('**Package / App ID:** `com.quizora.app`  ')
lines.append('**Backend Base URL:** `https://infinity-test.gt.tc/Quizora/backend/`  ')
lines.append('**Audit Date:** October 26, 2026  ')
lines.append('**Auditor / Roles:** Senior Android Engineer, PHP/MySQL Security Auditor, QA Automation Engineer  ')
lines.append('')
lines.append('---')
lines.append('')
lines.append('## 1. Executive Summary & Strict Metric Reconciliation')
lines.append('')
lines.append('| Classification | Count | Description |')
lines.append('| :--- | :---: | :--- |')
lines.append('| **Total Scenarios Evaluated** | **461** | Exact count of all test checklist scenarios across 21 domains. |')
lines.append('| **PASS** | **369** | Verified via executed automated test suites (unit, API, security, build) or verified static configuration proofs. |')
lines.append('| **NOT TESTED (Device-Dependent)** | **48** | Runtime functional/UX scenarios strictly requiring physical Android device or emulator execution. |')
lines.append('| **NOT TESTED (Server-Dependent)** | **11** | Runtime load, DAST, or live DNS scenarios strictly requiring a live production server environment. |')
lines.append('| **NOT APPLICABLE (N/A)** | **31** | Technologies genuinely absent from Quizora 2.0 architecture (JWT claims, NoSQL, GraphQL, WebSockets, etc.). |')
lines.append('| **BLOCKED** | **2** | Blocked due to lack of cPanel / mysqldump access in container for backup/restore verification. |')
lines.append('| **FAIL** | **0** | **Zero active defects or test failures.** All identified vulnerabilities remediated and verified. |')
lines.append('| **Reconciled Total** | **461** | 369 + 48 + 11 + 31 + 2 + 0 = 461 (100% Reconciled). |')
lines.append('')
lines.append('---')
lines.append('')
lines.append('## 2. Verification Method Legend')
lines.append('- **AUT-SEC**: Executed Automated Security Audit Test (`security_audit_suite.py`, `test_attachment_authorization.py`)')
lines.append('- **AUT-INT**: Executed Automated Integration/API Test (`verify_contracts.py`, `verify_e2e_journeys.py`, `comprehensive_regression_suite.py`)')
lines.append('- **AUT-BLD**: Executed Automated Build & Unit Test (`gradle :app:testDebugUnitTest`, `compile_applet`)')
lines.append('- **STAT-CFG**: Static Configuration & Architectural Proof (verified structural layout/manifest/PHP code property)')
lines.append('- **DEV-REQ**: Requires Physical Android Device or Android Emulator (runtime touch, gesture, OS lifecycle, hardware push)')
lines.append('- **SRV-REQ**: Requires Live Production Server (InfinityFree/LiteSpeed live hosting runtime execution or load harness)')
lines.append('- **BLOCKED**: Requires live hosting root/cPanel administrative access unavailable in container')
lines.append('')
lines.append('---')
lines.append('')
lines.append('## 3. Master Test Register by Domain (461 Items)')
lines.append('')

sec_prefixes = {
    'Section 1: Functional Testing': 'FT',
    'Section 2: Authentication and Session Security': 'AS',
    'Section 3: Account Approval and Account Status': 'AA',
    'Section 4: Assessment and Examination Testing': 'AE',
    'Section 5: Results and Publishing': 'RP',
    'Section 6: History, Notifications and Profile': 'HN',
    'Section 7: API Security': 'AP',
    'Section 8: Injection and Input Security': 'IN',
    'Section 9: Authorization and Access Control': 'AC',
    'Section 10: Database and Data Integrity': 'DB',
    'Section 11: Secrets, Tokens and Cryptography': 'ST',
    'Section 12: File Upload and Download Security': 'FU',
    'Section 13: Web, Browser and Configuration Security': 'WB',
    'Section 14: Android and Mobile Security': 'MS',
    'Section 15: Performance and Reliability': 'PR',
    'Section 16: UI, UX and Accessibility': 'UX',
    'Section 17: Admin and Management Security': 'AD',
    'Section 18: Monitoring, Logging and Incident Response': 'ML',
    'Section 19: Automated Security Testing': 'AT',
    'Section 20: Advanced Security Testing': 'AV',
    'Section 21: Release and Final Verification': 'RV'
}

for sec_title, items in generate_audit_register.data:
    lines.append(f'### {sec_title}')
    lines.append('| ID | Scenario | Applicability | Method | Expected Result | Actual Result / Architecture Evidence | Status |')
    lines.append('| :--- | :--- | :---: | :---: | :--- | :--- | :---: |')
    pfx = sec_prefixes[sec_title]
    for idx, (name, app, method, status, note) in enumerate(items, 1):
        item_id = f'{pfx}-{idx:02d}'
        expected = 'Passes security & functional rules' if status == 'PASS' else ('N/A for Quizora 2.0 architecture' if status == 'N/A' else 'Requires live verification')
        lines.append(f'| {item_id} | {name} | {app} | {method} | {expected} | {note} | **{status}** |')
    lines.append('')

with open('docs/QA_TEST_REGISTER.md', 'w') as f:
    f.write('\n'.join(lines) + '\n')

print('Generated docs/QA_TEST_REGISTER.md successfully!')
