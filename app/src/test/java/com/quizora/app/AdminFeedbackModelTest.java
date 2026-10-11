package com.quizora.app;

import com.google.gson.Gson;
import com.quizora.app.activities.AdminFeedbackDetailsActivity;
import com.quizora.app.models.AdminFeedbackModel;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AdminFeedbackModelTest {

    @Test
    public void testModelParsingAndFormatting() {
        String json = "{\n" +
                "  \"id\": 42,\n" +
                "  \"student_id\": 101,\n" +
                "  \"first_name\": \"Jane\",\n" +
                "  \"last_name\": \"Doe\",\n" +
                "  \"email\": \"jane.doe@quizora.app\",\n" +
                "  \"class_name\": \"Grade 10-A\",\n" +
                "  \"category\": \"TEST_EXPERIENCE\",\n" +
                "  \"rating\": 5,\n" +
                "  \"message\": \"The mathematics test timer was very accurate and intuitive.\",\n" +
                "  \"created_at\": \"2026-10-11 10:15:00\"\n" +
                "}";

        AdminFeedbackModel model = new Gson().fromJson(json, AdminFeedbackModel.class);

        assertNotNull(model);
        assertEquals(42L, model.getId());
        assertEquals(101L, model.getStudentId());
        assertEquals("Jane", model.getFirstName());
        assertEquals("Doe", model.getLastName());
        assertEquals("Jane Doe", model.getFullName());
        assertEquals("JD", model.getInitials());
        assertEquals("jane.doe@quizora.app", model.getEmail());
        assertEquals("Grade 10-A", model.getClassName());
        assertEquals("TEST_EXPERIENCE", model.getCategory());
        assertEquals("Test Experience", model.getCategoryDisplay());
        assertEquals(5, model.getRating());
        assertEquals("The mathematics test timer was very accurate and intuitive.", model.getMessage());
        assertEquals("2026-10-11 10:15:00", model.getCreatedAt());
    }

    @Test
    public void testCategoryDisplayMappings() {
        AdminFeedbackModel model = new AdminFeedbackModel();

        model.setCategory("APP_PERFORMANCE");
        assertEquals("App Performance", model.getCategoryDisplay());

        model.setCategory("QUESTION_ERROR");
        assertEquals("Question Error", model.getCategoryDisplay());

        model.setCategory("GENERAL");
        assertEquals("General", model.getCategoryDisplay());

        model.setCategory("UNKNOWN_VAL");
        assertEquals("General", model.getCategoryDisplay());
    }

    @Test
    public void testIntentConstants() {
        assertEquals("extra_feedback_model", AdminFeedbackDetailsActivity.EXTRA_FEEDBACK_MODEL);
        assertEquals("extra_feedback_json", AdminFeedbackDetailsActivity.EXTRA_FEEDBACK_JSON);
        assertEquals("extra_feedback_id", AdminFeedbackDetailsActivity.EXTRA_FEEDBACK_ID);
    }
}
