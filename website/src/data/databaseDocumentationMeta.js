export const DB_SECTIONS = [
  { id: 'overview', num: 1, title: 'Database Overview' },
  { id: 'stats', num: 2, title: 'Database Statistics' },
  { id: 'architecture', num: 3, title: 'Database Architecture' },
  { id: 'modules', num: 4, title: 'Functional Modules' },
  { id: 'erd', num: 5, title: 'Entity Relationship Diagram' },
  { id: 'directory', num: 6, title: 'Database Tables and Their Functions' },
  { id: 'structures', num: 7, title: 'Complete Table Structures' },
  { id: 'constraints', num: 8, title: 'Database Keys and Constraints' },
  { id: 'relationships', num: 9, title: 'Database Relationships' },
  { id: 'fkref', num: 10, title: 'Foreign Key Reference' },
  { id: 'indexing', num: 11, title: 'Database Indexing' },
  { id: 'integrity', num: 12, title: 'Referential Integrity' },
  { id: 'security', num: 13, title: 'Database Security' },
  { id: 'operations', num: 14, title: 'Database Operations and Management' },
  { id: 'summary', num: 15, title: 'Database Design Summary' },
];

export const DB_SYSTEM_PROPERTIES = [
  { label: 'Database Management System', value: 'MariaDB 11.4.13 (MySQL-compatible)' },
  { label: 'Database Type', value: 'Relational (RDBMS)' },
  { label: 'Storage Engine', value: 'InnoDB' },
  { label: 'Character Set', value: 'utf8mb4' },
  { label: 'Collation', value: 'utf8mb4_unicode_ci (utf8mb4_bin on selected columns)' },
  { label: 'Backend Technology', value: 'PHP REST services (PHP 7.2.22 export environment)' },
  { label: 'Total Tables', value: '30' },
  { label: 'Architecture', value: 'Android app + website → PHP backend → database' },
];

export const DB_STATISTICS = [
  { label: 'Total Tables', value: '30', iconKey: 'tables' },
  { label: 'Total Columns', value: '246', iconKey: 'columns' },
  { label: 'Foreign Keys', value: '34', iconKey: 'fk' },
  { label: 'Primary Keys', value: '25', iconKey: 'pk' },
  { label: 'Unique Keys', value: '17', iconKey: 'uq' },
  { label: 'Secondary Indexes', value: '57', iconKey: 'idx' },
];

export const DB_ARCHITECTURE_NODES = [
  { title: 'Android App', subtitle: 'Java / XML', tone: 'neutral' },
  { title: 'Website', subtitle: 'Admin and student pages', tone: 'neutral' },
  { title: 'PHP Backend', subtitle: 'REST services', tone: 'brand' },
  { title: 'Database', subtitle: 'MariaDB · InnoDB · utf8mb4', tone: 'dark' },
];

export const DB_ARCHITECTURE_PILLARS = [
  {
    title: 'Backend-controlled access',
    description: 'Clients call PHP services only. Credentials and queries stay on the server.',
  },
  {
    title: 'Relational model',
    description: '30 tables linked by 34 declared foreign keys, with junction tables for many-to-many data.',
  },
  {
    title: 'Server-side time rules',
    description: 'Attempt start and deadline are stored as server datetime values, not client values.',
  },
];

export const DB_MODULE_NAMES = [
  'Identity & Access',
  'Academic Management',
  'Assessment Design',
  'Attempts & Evaluation',
  'Notifications',
  'Support & Feedback',
  'Knowledge Base',
  'System Management',
];

export const DB_MODULES = [
  {
    num: '01',
    iconKey: 'identity',
    title: 'Identity & Access',
    description: 'Accounts, email OTP challenges, sessions, device tokens and profile change requests.',
    countLabel: '5 tables',
    tables: ['users', 'email_otps', 'user_sessions', 'profile_change_requests', 'user_device_tokens'],
  },
  {
    num: '02',
    iconKey: 'academic',
    title: 'Academic Management',
    description: 'Classes, promotion history, student groups and group membership.',
    countLabel: '4 tables',
    tables: ['classes', 'student_groups', 'student_group_members', 'class_upgrade_history'],
  },
  {
    num: '03',
    iconKey: 'assessment',
    title: 'Assessment Design',
    description: 'Tests, question bank, answer options, test composition and assignments.',
    countLabel: '5 tables',
    tables: ['tests', 'questions', 'question_options', 'test_questions', 'test_assignments'],
  },
  {
    num: '04',
    iconKey: 'attempts',
    title: 'Attempts & Evaluation',
    description: 'Timed attempts, deadlines, answers and aggregate results.',
    countLabel: '2 tables',
    tables: ['test_attempts', 'attempt_answers'],
  },
  {
    num: '05',
    iconKey: 'notifications',
    title: 'Notifications',
    description: 'Announcements and per-user delivery and read state.',
    countLabel: '2 tables',
    tables: ['notifications', 'user_notifications'],
  },
  {
    num: '06',
    iconKey: 'support',
    title: 'Support & Feedback',
    description: 'Student feedback, support tickets and ticket messages.',
    countLabel: '3 tables',
    tables: ['feedbacks', 'support_complaints', 'support_complaint_messages'],
  },
  {
    num: '07',
    iconKey: 'knowledge',
    title: 'Knowledge Base',
    description: 'Help categories, articles, FAQs, translations and help conversations.',
    countLabel: '7 tables',
    tables: [
      'help_categories',
      'help_articles',
      'help_article_translations',
      'help_faqs',
      'help_faq_translations',
      'help_conversations',
      'help_conversation_messages',
    ],
  },
  {
    num: '08',
    iconKey: 'system',
    title: 'System Management',
    description: 'Application version policy and audit activity logs.',
    countLabel: '2 tables',
    tables: ['app_versions', 'activity_logs'],
  },
];

export const DB_CONSTRAINTS = [
  {
    title: 'PRIMARY KEY',
    description: 'Uniquely identifies each row; never NULL.',
    examplePrefix: 'Every table with a declared key uses an auto-incrementing ',
    codes: ['id', 'users.id'],
    exampleMiddle: ', e.g. ',
    exampleSuffix: '.',
  },
  {
    title: 'FOREIGN KEY',
    description: 'Ties a child column to a parent row so orphan references are rejected.',
    examplePrefix: '',
    codes: ['test_attempts.student_id', 'users.id', 'fk_attempts_student_id'],
    customExample: 'test_attempts.student_id → users.id (fk_attempts_student_id).',
  },
  {
    title: 'UNIQUE',
    description: 'Blocks duplicate values, singly or as a combination.',
    customExample: 'users.email; test_attempts (test_id, student_id) allows one attempt per student per test.',
  },
  {
    title: 'NOT NULL',
    description: 'Requires a value on every row.',
    customExample: 'users.first_name, test_attempts.server_deadline.',
  },
  {
    title: 'DEFAULT',
    description: 'Supplies a value when none is given, including timestamps.',
    customExample: "users.approval_status defaults to 'PENDING'; created_at to current_timestamp().",
  },
  {
    title: 'ENUM',
    description: 'Limits a column to a fixed list of values.',
    customExample: "users.role: 'STUDENT', 'ADMIN'; test_attempts.status: 'IN_PROGRESS', 'SUBMITTED', 'TIMED_OUT'.",
  },
  {
    title: 'AUTO_INCREMENT',
    description: 'Generates sequential numeric identifiers.',
    customExample: 'id columns, declared as BIGINT UNSIGNED.',
  },
  {
    title: 'INDEX',
    description: 'Speeds up lookups, filters and joins.',
    customExample: 'idx_users_role_status on role, approval_status, status.',
  },
];

export const DB_INDEXING_HIGHLIGHTS = [
  {
    title: 'Searching',
    description: 'Lookups by users.email, support_complaints.complaint_code or user_sessions.session_token_hash use unique indexes.',
  },
  {
    title: 'Filtering',
    description: 'Composite indexes such as status, start_time, end_time on tests serve filters that combine those columns, leftmost column first.',
  },
  {
    title: 'Retrieval',
    description: 'Foreign key indexes speed up joins, for example attempts by student or notifications by user.',
  },
];

export const DB_INTEGRITY_IMPLEMENTED = [
  '34 declared foreign keys prevent references to missing parent rows.',
  'Unique keys prevent duplicate emails, assignments, memberships and attempts.',
  'ENUM columns restrict statuses such as approval, attempt and role values.',
  'NOT NULL and DEFAULT values keep required fields complete.',
  'Attempt start and deadline are stored as server datetimes.',
];

export const DB_SECURITY_DOCUMENTED = [
  { label: 'Hashing:', detail: 'BCrypt for passwords and PINs (password_hash, pin_hash).' },
  { label: 'OTP:', detail: 'Hashed (otp_hash), with expires_at, is_used and attempt_count.' },
  { label: 'Sessions:', detail: 'SHA-256 token hash in session_token_hash; raw tokens are not stored.' },
  { label: 'Single-device sessions:', detail: 'is_active and revoked_at track revoked sessions.' },
  { label: 'Role-based access:', detail: 'users.role is STUDENT or ADMIN.' },
  { label: 'Account approval:', detail: 'PENDING, APPROVED or REJECTED with approver and timestamp.' },
  { label: 'Attempt deadlines:', detail: 'server_deadline enforced server-side.' },
  { label: 'Backend-controlled access:', detail: 'Clients never connect to the database.' },
];

export const DB_SECURITY_RECOMMENDATIONS = [
  'Schedule regular automated backups and keep copies off the server.',
  'Test restoring a backup periodically.',
  'Use a least-privilege database account for the PHP backend.',
  'Export a fresh structure-only SQL file before schema changes.',
];

export const DB_OPERATION_WORKFLOWS = [
  {
    title: 'Registration',
    steps: [
      { type: 'table', name: 'email_otps' },
      { type: 'table', name: 'users' },
      { type: 'label', text: 'approval status' },
    ],
  },
  {
    title: 'Authentication',
    steps: [
      { type: 'table', name: 'users' },
      { type: 'table', name: 'user_sessions' },
    ],
  },
  {
    title: 'Test creation',
    steps: [
      { type: 'table', name: 'tests' },
      { type: 'table', name: 'test_questions' },
      { type: 'table', name: 'questions' },
      { type: 'table', name: 'question_options' },
    ],
  },
  {
    title: 'Assignment',
    steps: [
      { type: 'table', name: 'student_groups' },
      { type: 'table', name: 'test_assignments' },
      { type: 'table', name: 'users' },
    ],
  },
  {
    title: 'Attempt and evaluation',
    steps: [
      { type: 'table', name: 'test_attempts' },
      { type: 'table', name: 'attempt_answers' },
      { type: 'label', text: 'aggregate score' },
    ],
  },
  {
    title: 'Notifications',
    steps: [
      { type: 'table', name: 'notifications' },
      { type: 'table', name: 'user_notifications' },
      { type: 'table', name: 'user_device_tokens' },
    ],
  },
  {
    title: 'Support',
    steps: [
      { type: 'table', name: 'support_complaints' },
      { type: 'table', name: 'support_complaint_messages' },
    ],
  },
  {
    title: 'Promotion',
    steps: [
      { type: 'table', name: 'classes' },
      { type: 'table', name: 'class_upgrade_history' },
      { type: 'table', name: 'users' },
    ],
  },
];

export const DB_CRUD_PILLARS = [
  {
    title: 'Create and update',
    description: 'Records are written by PHP services; timestamps such as created_at and updated_at default automatically.',
  },
  {
    title: 'Read',
    description: 'Services return only the data a role is allowed to see.',
  },
  {
    title: 'Delete and maintenance',
    description: 'Deletes are limited by foreign keys. Audit entries go to activity_logs; back up before schema changes.',
  },
];

export const DB_DESIGN_STRENGTHS = [
  'Users, classes, tests, questions and options are separate entities, which reduces duplication.',
  'Junction tables model many-to-many data with composite unique keys.',
  'Indexes cover common filters on status, role, deadline and ownership.',
  'Sensitive values are stored as hashes.',
];

export const DB_DESIGN_TRADEOFFS = [
  'Attempt aggregates (score, counts) are stored for fast reads, so they must be kept consistent by the backend.',
  'Seven logical relationships are not backed by foreign keys.',
  'Full 3NF compliance cannot be confirmed from the export alone.',
];
