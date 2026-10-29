# Quizora 2.0 — Web Portal

Production-ready React, Vite, and Tailwind CSS frontend for **Quizora 2.0**, fully synchronized with the existing PHP REST API (`/backend/api/`) and MySQL/MariaDB database.

---

## 1. Architecture & Portals

The application provides three unified portals:

### A. Public Institutional Website
- **Home (`/`)**: Value propositions, live version status (`/api/app/version.php`), security highlights, and feature previews.
- **Features (`/features`)**: Assessment capabilities, zero-trust integrity, anti-cheat mechanisms, and support helpdesk details.
- **How It Works (`/how-it-works`)**: End-to-end student lifecycle and faculty administration workflows.
- **FAQ (`/faq`)**: Live accordion knowledge base fetched dynamically from `/api/help/faqs.php`.
- **About (`/about`)**: Academic mission, architecture pillars, and engineering stack specifications.
- **Contact (`/contact`)**: Institutional inquiry form and department communication channels.
- **Compliance (`/privacy` & `/terms`)**: Educational data privacy policy, single-device session integrity, and academic honor code.
- **Android APK (`/app`)**: Direct download page for the companion native Android Java app (`com.quizora.app`).
- **Portal Gateways (`/login`, `/login/admin`, `/login/student`, `/register`)**: Role-based authentication routes with OTP verification and password/PIN quick sign-in.

### B. Administrator Console (`/admin/*`)
- **Dashboard (`/admin/dashboard`)**: Aggregated metrics from `/api/admin/dashboard.php` (total students, pending approvals, active exams, completed attempts).
- **Student Directory (`/admin/students`)**: Roster search, class/status filtering, and active state toggling (`/api/admin/student_status.php`).
- **Pending Approvals (`/admin/approvals`)**: Queue for new student registrations with one-click approval and rejection reason dialogs.
- **Academic Transfer Requests (`/admin/profile-requests`)**: Review and approve/reject student cohort change requests.
- **Classes & Batches (`/admin/classes`)**: Department and cohort management.
- **Student Groups (`/admin/groups`)**: Create cross-class clusters, view members, and assign custom tests.
- **Class Promotions (`/admin/promotions`)**: Bulk promote students between academic years with audit history.
- **Examinations Management (`/admin/tests`)**: Test authoring, metadata editing, question count tracking, and publish/unpublish controls.
- **Question Bank (`/admin/tests/:testId/questions`)**: Multiple-choice and true/false question builder with option-level answer keys and point weights.
- **Cohort Assignments (`/admin/tests/:testId/assign`)**: Test distribution to classes and groups with assignment lock enforcement once exams are active.
- **Results & Score Releases (`/admin/results`)**: Attempt evaluations and instant/manual result release toggling (`/api/admin/tests/publish_results.php`).
- **Support Inbox (`/admin/complaints`)**: Helpdesk tickets with multi-image screenshot previews streamed through an authenticated authorization gateway.
- **Ticket Thread (`/admin/complaints/:id`)**: Chronological messaging thread with status transition controls and reply composer.
- **Feedback (`/admin/feedback`)**: Student 1–5 star ratings and faculty resolution replies.
- **Announcements (`/admin/announcements`)**: Broadcast announcements dispatched via Firebase Cloud Messaging.
- **Settings (`/admin/settings`)**: Administrator profile updating and password changes.

### C. Student Portal (`/student/*`)
- **Dashboard (`/student/dashboard`)**: Summary of pending and completed tests, average percentage score, and upcoming exams.
- **My Tests (`/student/tests`)**: Active examinations with instructions modal and attempt launch buttons.
- **Test Taking Interface (`/student/tests/:testId/take`)**: Live countdown timer, option-click autosave (`/api/attempts/save_answer.php`), question navigator palette, and submission modal.
- **Results & Performance Breakdown (`/student/results`)**: Comprehensive past attempt review. Respects manual result release policy (withholds answers until released by faculty).
- **Announcements (`/student/announcements`)**: Class and institutional broadcast alerts with "mark as read" capability.
- **Account & Security (`/student/profile`)**: Personal details, class transfer requests, password updates, and 4-6 digit security PIN configuration.
- **Support Tickets (`/student/complaints`)**: File new tickets with up to 3 image screenshot attachments, and follow up in live conversation threads.
- **Platform Feedback (`/student/feedback`)**: Share ratings and comments on examination experiences.

---

## 2. Environment Configuration

The website connects to the production PHP REST API on Render via the `VITE_API_BASE_URL` variable:

```bash
# website/.env or Render Static Site Environment Variable
VITE_API_BASE_URL=https://quizora-api-9ncl.onrender.com
```

If `VITE_API_BASE_URL` is omitted, the application automatically defaults to `https://quizora-api-9ncl.onrender.com/`.

---

## 3. Render Static Site Deployment Settings

Configure the Render Static Site service with the following settings:

| Setting | Value |
| :--- | :--- |
| **Site Name** | `quizora-2-0` |
| **Site URL** | `https://quizora-2-0.onrender.com` |
| **Backend API** | `https://quizora-api-9ncl.onrender.com` |
| **Root Directory** | `website` (if repo root is imported) or `./` |
| **Build Command** | `npm run build` |
| **Publish Directory** | `dist` |
| **Environment Variables** | `VITE_API_BASE_URL` = `https://quizora-api-9ncl.onrender.com` |

### SPA Client-Side Routing & Rewrites

Render Static Sites support the `_redirects` file generated in `website/public/_redirects` which is automatically copied to `dist/_redirects` during `vite build`:

```
/*    /index.html   200
```

Alternatively, in the Render Dashboard under **Redirects/Rewrites**:
- **Source**: `/*`
- **Destination**: `/index.html`
- **Action**: `Rewrite`

---

## 4. Local Development & Production Build

From the root of the project:

```bash
# Install dependencies
npm --prefix website install

# Start local Vite development server
npm --prefix website run dev

# Compile production-ready bundle
npm --prefix website run build
```

Production artifacts are output to `website/dist/`.
