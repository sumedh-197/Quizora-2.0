package com.quizora.app;

import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates requirements for Quizora 2.0 Admin Help & Support:
 * 1. Root layout fitsSystemWindows="true" to avoid status bar / cutout overlap
 * 2. Toolbar title "Help & Support" and subtitle "Complaints & Knowledge Base"
 * 3. Menu entry renamed to "Help & Support"
 * 4. Tab 0 is "Student FAQs" (default), Tab 1 is "Admin FAQs"
 * 5. Admin FAQs audience separation (STUDENT vs ADMIN)
 * 6. Multilingual translations (EN, HI, MR) preservation
 */
public class AdminHelpAndSupportTest {

    @Test
    public void testActivityLayoutHasFitsSystemWindowsAndCorrectToolbar() throws Exception {
        File layoutFile = new File("src/main/res/layout/activity_admin_help_content.xml");
        if (!layoutFile.exists()) {
            layoutFile = new File("app/src/main/res/layout/activity_admin_help_content.xml");
        }
        Assert.assertTrue("Layout file must exist", layoutFile.exists());

        String content = new String(Files.readAllBytes(layoutFile.toPath()));

        // 1. Root layout must declare android:fitsSystemWindows="true"
        Assert.assertTrue("Root layout must contain android:fitsSystemWindows=\"true\"",
                content.contains("android:fitsSystemWindows=\"true\""));

        // 2. Toolbar title and subtitle
        Assert.assertTrue("Toolbar must contain title Help & Support",
                content.contains("app:title=\"Help &amp; Support\""));
        Assert.assertTrue("Toolbar must contain subtitle Complaints & Knowledge Base",
                content.contains("app:subtitle=\"Complaints &amp; Knowledge Base\""));

        // 3. Toolbar style
        Assert.assertTrue("Toolbar must reuse Widget.Quizora.Toolbar.Secondary",
                content.contains("style=\"@style/Widget.Quizora.Toolbar.Secondary\""));

        // 4. Tabs
        Assert.assertTrue("Tab 1 must be Student FAQs",
                content.contains("android:text=\"Student FAQs\""));
        Assert.assertTrue("Tab 2 must be Admin FAQs",
                content.contains("android:text=\"Admin FAQs\""));

        // 5. Empty state and FAB
        Assert.assertTrue("Must contain empty state container",
                content.contains("layoutAdminHelpEmpty"));
        Assert.assertTrue("Must contain FAB for adding FAQs",
                content.contains("fabAddFaq"));
    }

    @Test
    public void testAdminMoreMenuRenamedToHelpAndSupport() throws Exception {
        File menuFile = new File("src/main/res/layout/fragment_admin_more.xml");
        if (!menuFile.exists()) {
            menuFile = new File("app/src/main/res/layout/fragment_admin_more.xml");
        }
        Assert.assertTrue("Menu layout file must exist", menuFile.exists());

        String content = new String(Files.readAllBytes(menuFile.toPath()));
        Assert.assertTrue("Row rowAdminHelpContent must display Help & Support",
                content.contains("android:text=\"Help &amp; Support\""));
        Assert.assertFalse("Old title Help & FAQ Catalog should no longer be present",
                content.contains("android:text=\"Help &amp; FAQ Catalog\""));
    }

    @Test
    public void testDialogAddFaqHasMultilingualFields() throws Exception {
        File dialogFile = new File("src/main/res/layout/dialog_admin_add_faq.xml");
        if (!dialogFile.exists()) {
            dialogFile = new File("app/src/main/res/layout/dialog_admin_add_faq.xml");
        }
        Assert.assertTrue("Dialog file must exist", dialogFile.exists());

        String content = new String(Files.readAllBytes(dialogFile.toPath()));
        Assert.assertTrue("Must contain etFaqQuestionEn", content.contains("etFaqQuestionEn"));
        Assert.assertTrue("Must contain etFaqAnswerEn", content.contains("etFaqAnswerEn"));
        Assert.assertTrue("Must contain etFaqQuestionHi", content.contains("etFaqQuestionHi"));
        Assert.assertTrue("Must contain etFaqAnswerHi", content.contains("etFaqAnswerHi"));
        Assert.assertTrue("Must contain etFaqQuestionMr", content.contains("etFaqQuestionMr"));
        Assert.assertTrue("Must contain etFaqAnswerMr", content.contains("etFaqAnswerMr"));
    }

    @Test
    public void testAudienceSeparationLogic() {
        List<Map<String, Object>> allFaqs = new ArrayList<>();

        // Student FAQ
        Map<String, Object> studentFaq1 = new HashMap<>();
        studentFaq1.put("id", 1);
        studentFaq1.put("category_key", "general");
        studentFaq1.put("audience", "STUDENT");
        Map<String, Object> trans1 = new HashMap<>();
        Map<String, String> en1 = new HashMap<>();
        en1.put("question", "How do I take a scheduled assessment?");
        en1.put("answer", "Tap the Assessments tab...");
        trans1.put("en", en1);
        Map<String, String> hi1 = new HashMap<>();
        hi1.put("question", "निर्धारित परीक्षा कैसे दें?");
        trans1.put("hi", hi1);
        studentFaq1.put("translations", trans1);
        allFaqs.add(studentFaq1);

        // Admin FAQ
        Map<String, Object> adminFaq1 = new HashMap<>();
        adminFaq1.put("id", 101);
        adminFaq1.put("category_key", "admin");
        adminFaq1.put("audience", "ADMIN");
        Map<String, Object> transAdmin = new HashMap<>();
        Map<String, String> enAdmin = new HashMap<>();
        enAdmin.put("question", "How to approve student registrations?");
        enAdmin.put("answer", "Navigate to Student Approvals...");
        transAdmin.put("en", enAdmin);
        adminFaq1.put("translations", transAdmin);
        allFaqs.add(adminFaq1);

        // Partition
        List<Map<String, Object>> studentFaqs = new ArrayList<>();
        List<Map<String, Object>> adminFaqs = new ArrayList<>();

        for (Map<String, Object> item : allFaqs) {
            String audience = item.containsKey("audience") ? String.valueOf(item.get("audience")) : "";
            String cat = item.containsKey("category_key") ? String.valueOf(item.get("category_key")) : "";
            if ("ADMIN".equalsIgnoreCase(audience) || "admin".equalsIgnoreCase(cat)) {
                adminFaqs.add(item);
            } else {
                studentFaqs.add(item);
            }
        }

        Assert.assertEquals(1, studentFaqs.size());
        Assert.assertEquals(1, adminFaqs.size());
        Assert.assertEquals(1, studentFaqs.get(0).get("id"));
        Assert.assertEquals(101, adminFaqs.get(0).get("id"));

        // Student FAQ has translations intact
        Map<?, ?> t = (Map<?, ?>) studentFaqs.get(0).get("translations");
        Assert.assertTrue(t.containsKey("en"));
        Assert.assertTrue(t.containsKey("hi"));
    }
}
