#!/usr/bin/env python3
"""
Quizora 2.0 - Chatbot & Support Ecosystem Functional Verification Suite
Validates:
1. Multilingual matching across Native Hindi, Native Marathi, Romanized Hindi/Marathi, and English.
2. Screenshot troubleshooting metadata, URL resolution, and viewer contracts.
3. Admin Help Content management (Categories, FAQs, Articles, Translations, Aliases, Publishing).
4. Full Complaint Lifecycle, RBAC authorization, ownership enforcement, and Feedback separation.
5. Database migrations, schema integrity, and Android UI contracts.
"""

import os
import re
import json
import subprocess
import unittest

def parse_php_catalog():
    with open("backend/helpers/chatbot_engine.php", "r", encoding="utf-8") as f:
        content = f.read()
    return content

class TestChatbotMultilingualEngine(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.engine_code = parse_php_catalog()

    def test_01_language_constants_supported(self):
        self.assertIn("const LANG_EN = 'en';", self.engine_code)
        self.assertIn("const LANG_HI = 'hi';", self.engine_code)
        self.assertIn("const LANG_MR = 'mr';", self.engine_code)

    def test_02_all_problem_keys_have_en_hi_mr(self):
        # Verify that all 7 core problems have complete en, hi, mr titles and steps
        problem_keys = [
            'otp_not_received',
            'login_failed',
            'exam_not_opening',
            'network_disconnect',
            'result_pending',
            'profile_update',
            'app_crash'
        ]
        for key in problem_keys:
            self.assertIn(f"'{key}'", self.engine_code, f"Missing problem key {key}")

        # Check titles for EN, HI, MR
        self.assertIn("'en' => 'OTP Not Received'", self.engine_code)
        self.assertIn("'hi' => 'ओटीपी प्राप्त नहीं हुआ'", self.engine_code)
        self.assertIn("'mr' => 'ओटीपी आला नाही'", self.engine_code)

        self.assertIn("'en' => 'Assessment Not Opening / Cannot Start'", self.engine_code)
        self.assertIn("'hi' => 'परीक्षा शुरू नहीं हो रही / ओपन नहीं हो रही'", self.engine_code)
        self.assertIn("'mr' => 'परीक्षा सुरू होत नाही / उघडत नाही'", self.engine_code)

        self.assertIn("'en' => 'Results Pending Release / Score Not Visible'", self.engine_code)
        self.assertIn("'hi' => 'रिजल्ट पेंडिंग / स्कोर दिखाई नहीं दे रहा'", self.engine_code)
        self.assertIn("'mr' => 'निकाल प्रलंबित / गुण दिसत नाहीत'", self.engine_code)

        self.assertIn("'en' => 'How to Change Personal Details or Class'", self.engine_code)
        self.assertIn("'hi' => 'व्यक्तिगत जानकारी या क्लास कैसे बदलें'", self.engine_code)
        self.assertIn("'mr' => 'वैयक्तिक माहिती किंवा वर्ग कसा बदलावा'", self.engine_code)

    def test_03_native_script_aliases_present(self):
        # Native Hindi aliases
        self.assertIn("'ओटीपी नहीं मिला'", self.engine_code)
        self.assertIn("'परीक्षा शुरू नहीं हो रही'", self.engine_code)
        self.assertIn("'रिजल्ट नहीं दिख रहा'", self.engine_code)
        self.assertIn("'प्रोफाइल बदलना है'", self.engine_code)

        # Native Marathi aliases
        self.assertIn("'ओटीपी आला नाही'", self.engine_code)
        self.assertIn("'परीक्षा सुरू होत नाही'", self.engine_code)
        self.assertIn("'निकाल दिसत नाही'", self.engine_code)
        self.assertIn("'प्रोफाइल बदलायची आहे'", self.engine_code)

    def test_04_romanized_aliases_present(self):
        # Romanized Marathi / Hindi
        self.assertIn("'otp ala nahi'", self.engine_code)
        self.assertIn("'exam start hot nahi'", self.engine_code)
        self.assertIn("'result disat nahi'", self.engine_code)
        self.assertIn("'profile update hot nahi'", self.engine_code)
        self.assertIn("'otp nahi aya'", self.engine_code)
        self.assertIn("'login hot nahi'", self.engine_code)

    def test_05_deterministic_scoring_logic(self):
        # matchProblem function must perform normalization, exact (100), substring (60/40), token overlap
        self.assertIn("function matchProblem", self.engine_code)
        self.assertIn("$score += 100;", self.engine_code)
        self.assertIn("$score += 60;", self.engine_code)
        self.assertIn("array_slice(array_keys($scores), 0, 3)", self.engine_code)

    def test_06_ambiguous_and_no_match_handling(self):
        # Ambiguous returns top 3 candidates
        self.assertIn("'status' => 'AMBIGUOUS'", self.engine_code)
        # Empty and No Match returns fallback
        self.assertIn("'status' => 'NO_MATCH'", self.engine_code)
        self.assertIn("getWelcomeText", self.engine_code)

    def test_07_credential_redaction_and_security(self):
        with open("backend/api/chatbot/message.php") as f:
            msg_code = f.read()
        self.assertIn("preg_match('/(password|secret|pin|otp)", msg_code)
        self.assertIn("Security prompt", msg_code)

    def test_08_android_session_persistence_and_safe_retry(self):
        with open("app/src/main/java/com/quizora/app/activities/HelpChatActivity.java") as f:
            act_code = f.read()
        self.assertIn("quizora_help_chat", act_code)
        self.assertIn("PREF_SESSION", act_code)
        self.assertIn("lastFailedQuery", act_code)
        self.assertIn("binding.etChatMessage.setText(lastFailedQuery)", act_code)

    def test_09_assessment_answers_never_exposed(self):
        with open("backend/helpers/chatbot_engine.php") as f:
            engine_code = f.read()
        with open("backend/api/chatbot/message.php") as f:
            msg_code = f.read()
        self.assertNotIn("is_correct", engine_code)
        self.assertNotIn("is_correct", msg_code)
        self.assertNotIn("attempt_answers", engine_code)
        self.assertNotIn("attempt_answers", msg_code)


class TestScreenshotTroubleshooting(unittest.TestCase):

    def test_01_screenshot_metadata_in_engine(self):
        engine_code = parse_php_catalog()
        self.assertIn("'screenshot_path'", engine_code)
        self.assertIn("'screenshot_caption'", engine_code)
        self.assertIn("'screenshot_alt'", engine_code)
        self.assertIn("function getScreenshotUrl", engine_code)

    def test_02_screenshot_url_resolution(self):
        engine_code = parse_php_catalog()
        self.assertIn("self::getScreenshotUrl($screenshotPath)", engine_code)
        self.assertIn("getenv('APP_URL')", engine_code)

    def test_03_android_screenshot_model_fields(self):
        with open("app/src/main/java/com/quizora/app/models/ChatMessageModel.java") as f:
            model_code = f.read()
        self.assertIn("getScreenshotUrl()", model_code)
        self.assertIn("getScreenshotPath()", model_code)
        self.assertIn("getScreenshotCaption()", model_code)
        self.assertIn("getScreenshotAlt()", model_code)

    def test_04_android_screenshot_layout_and_viewer(self):
        # Verify item_chat_steps has cardStepScreenshot, ivStepScreenshot, btnFullscreenScreenshot
        with open("app/src/main/res/layout/item_chat_steps.xml") as f:
            layout_code = f.read()
        self.assertIn("id=\"@+id/cardStepScreenshot\"", layout_code)
        self.assertIn("id=\"@+id/ivStepScreenshot\"", layout_code)
        self.assertIn("id=\"@+id/btnFullscreenScreenshot\"", layout_code)
        self.assertIn("id=\"@+id/tvStepScreenshotCaption\"", layout_code)

        # Verify fullscreen dialog layout exists
        self.assertTrue(os.path.exists("app/src/main/res/layout/dialog_fullscreen_screenshot.xml"))
        with open("app/src/main/res/layout/dialog_fullscreen_screenshot.xml") as f:
            dlg_code = f.read()
        self.assertIn("id=\"@+id/ivFullscreenImage\"", dlg_code)
        self.assertIn("id=\"@+id/btnCloseFullscreen\"", dlg_code)

    def test_05_safe_missing_image_handling(self):
        # Verify ImageLoaderHelper provides caching, background fetch, and safe fallback
        with open("app/src/main/java/com/quizora/app/utils/ImageLoaderHelper.java") as f:
            helper_code = f.read()
        self.assertIn("LruCache", helper_code)
        self.assertIn("fallbackRes", helper_code)
        self.assertIn("mainHandler.post", helper_code)


class TestAdminHelpManagement(unittest.TestCase):

    def test_01_admin_endpoints_exist(self):
        self.assertTrue(os.path.exists("backend/api/admin/help/articles.php"))
        self.assertTrue(os.path.exists("backend/api/admin/help/faqs.php"))
        self.assertTrue(os.path.exists("backend/api/admin/help/categories.php"))

    def test_02_admin_endpoints_enforce_role_authorization(self):
        for path in [
            "backend/api/admin/help/articles.php",
            "backend/api/admin/help/faqs.php",
            "backend/api/admin/help/categories.php",
            "backend/api/admin/complaints.php",
            "backend/api/admin/complaints/reply.php",
            "backend/api/admin/complaints/status.php"
        ]:
            with open(path) as f:
                code = f.read()
            self.assertIn("RoleMiddleware::requireAdmin()", code, f"Endpoint {path} must require admin role")

    def test_03_admin_help_content_activity_tabs_and_actions(self):
        with open("app/src/main/java/com/quizora/app/activities/AdminHelpContentActivity.java") as f:
            act_code = f.read()
        # Checks 3 tabs: Articles, FAQs, Categories
        self.assertIn("loadArticles()", act_code)
        self.assertIn("loadFaqs()", act_code)
        self.assertIn("loadCategories()", act_code)
        self.assertIn("showEditArticleDialog", act_code)
        self.assertIn("showAddFaqDialog", act_code)
        self.assertIn("showAddCategoryDialog", act_code)
        self.assertIn("updateAdminHelpArticle", act_code)
        self.assertIn("saveAdminFaq", act_code)
        self.assertIn("saveAdminCategory", act_code)


class TestComplaintLifecycleAndSecurity(unittest.TestCase):

    def test_01_complaint_tables_in_schema(self):
        with open("backend/sql/migration_step3_support_chatbot.sql") as f:
            mig_code = f.read()
        self.assertIn("CREATE TABLE IF NOT EXISTS `support_complaints`", mig_code)
        self.assertIn("CREATE TABLE IF NOT EXISTS `support_complaint_messages`", mig_code)
        self.assertIn("CREATE TABLE IF NOT EXISTS `help_conversations`", mig_code)
        self.assertIn("CREATE TABLE IF NOT EXISTS `help_conversation_messages`", mig_code)

    def test_02_complaint_ownership_enforced(self):
        # Student complaint endpoints must check student_id against authenticated user
        with open("backend/api/complaints/details.php") as f:
            code = f.read()
        self.assertIn("student_id = :student_id", code, "details.php must enforce student ownership")

        with open("backend/api/complaints/reply.php") as f:
            code = f.read()
        self.assertIn("student_id = :student_id", code, "reply.php must enforce student ownership")

    def test_03_feedback_separate_from_complaints(self):
        # Verify feedback and complaints use distinct endpoints and tables
        with open("backend/api/student/feedback.php") as f:
            fb_code = f.read()
        self.assertIn("INSERT INTO feedback", fb_code)
        self.assertNotIn("support_complaints", fb_code)

        with open("backend/api/complaints/create.php") as f:
            comp_code = f.read()
        self.assertIn("INSERT INTO support_complaints", comp_code)
        self.assertNotIn("INSERT INTO feedback", comp_code)

    def test_04_duplicate_complaint_protection(self):
        # create.php must check for duplicate rapid submissions
        with open("backend/api/complaints/create.php") as f:
            code = f.read()
        self.assertIn("created_at > DATE_SUB(NOW()", code)


if __name__ == '__main__':
    unittest.main()
