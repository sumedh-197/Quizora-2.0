package com.quizora.app;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.quizora.app.api.ApiClient;
import com.quizora.app.models.TestResultModel;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Locale;

public class TestResultScreenVerificationTest {

    private Gson gson;

    @Before
    public void setUp() throws Exception {
        Field boolField = ApiClient.class.getDeclaredField("BOOLEAN_ADAPTER");
        boolField.setAccessible(true);
        com.google.gson.TypeAdapter<Boolean> boolAdapter = (com.google.gson.TypeAdapter<Boolean>) boolField.get(null);

        Field intField = ApiClient.class.getDeclaredField("INTEGER_ADAPTER");
        intField.setAccessible(true);
        com.google.gson.TypeAdapter<Integer> intAdapter = (com.google.gson.TypeAdapter<Integer>) intField.get(null);

        gson = new GsonBuilder()
                .registerTypeAdapter(Boolean.TYPE, boolAdapter)
                .registerTypeAdapter(Boolean.class, boolAdapter)
                .registerTypeAdapter(Integer.TYPE, intAdapter)
                .registerTypeAdapter(Integer.class, intAdapter)
                .setDateFormat("yyyy-MM-dd HH:mm:ss")
                .setLenient()
                .create();
    }

    @Test
    public void testPublishedResultModelData() {
        String json = "{\n" +
                "  \"attempt_id\": 10,\n" +
                "  \"test_id\": 4,\n" +
                "  \"title\": \"New Exam\",\n" +
                "  \"subject\": \"Quizora Assessment Testing\",\n" +
                "  \"is_published\": true,\n" +
                "  \"score\": 1.0,\n" +
                "  \"total_marks\": 3.0,\n" +
                "  \"percentage\": 33.33,\n" +
                "  \"correct_count\": 1,\n" +
                "  \"wrong_count\": 2,\n" +
                "  \"unanswered_count\": 0,\n" +
                "  \"submission_time\": \"2026-10-17 10:30:00\",\n" +
                "  \"questions_review\": [\n" +
                "    {\n" +
                "      \"question_id\": 101,\n" +
                "      \"question_order\": 1,\n" +
                "      \"question_type\": \"SINGLE_MCQ\",\n" +
                "      \"question_text\": \"What is 2 + 2?\",\n" +
                "      \"is_answered\": true,\n" +
                "      \"is_correct\": true,\n" +
                "      \"marks\": 1.0,\n" +
                "      \"marks_awarded\": 1.0,\n" +
                "      \"selected_option_ids\": [2],\n" +
                "      \"options\": [\n" +
                "        {\"option_id\": 1, \"option_text\": \"3\", \"is_correct\": false},\n" +
                "        {\"option_id\": 2, \"option_text\": \"4\", \"is_correct\": true}\n" +
                "      ]\n" +
                "    },\n" +
                "    {\n" +
                "      \"question_id\": 102,\n" +
                "      \"question_order\": 2,\n" +
                "      \"question_type\": \"MULTI_MCQ\",\n" +
                "      \"question_text\": \"Select prime numbers:\",\n" +
                "      \"is_answered\": true,\n" +
                "      \"is_correct\": false,\n" +
                "      \"marks\": 1.0,\n" +
                "      \"marks_awarded\": 0.0,\n" +
                "      \"selected_option_ids\": [4],\n" +
                "      \"options\": [\n" +
                "        {\"option_id\": 3, \"option_text\": \"2\", \"is_correct\": true},\n" +
                "        {\"option_id\": 4, \"option_text\": \"4\", \"is_correct\": false},\n" +
                "        {\"option_id\": 5, \"option_text\": \"5\", \"is_correct\": true}\n" +
                "      ]\n" +
                "    },\n" +
                "    {\n" +
                "      \"question_id\": 103,\n" +
                "      \"question_order\": 3,\n" +
                "      \"question_type\": \"SINGLE_MCQ\",\n" +
                "      \"question_text\": \"Is the earth round?\",\n" +
                "      \"is_answered\": false,\n" +
                "      \"is_correct\": false,\n" +
                "      \"marks\": 1.0,\n" +
                "      \"marks_awarded\": 0.0,\n" +
                "      \"selected_option_ids\": [],\n" +
                "      \"options\": [\n" +
                "        {\"option_id\": 6, \"option_text\": \"True\", \"is_correct\": true},\n" +
                "        {\"option_id\": 7, \"option_text\": \"False\", \"is_correct\": false}\n" +
                "      ]\n" +
                "    }\n" +
                "  ]\n" +
                "}";

        TestResultModel model = gson.fromJson(json, TestResultModel.class);
        Assert.assertNotNull(model);
        Assert.assertTrue(model.isPublished());
        Assert.assertEquals("New Exam", model.getTitle());
        Assert.assertEquals("Quizora Assessment Testing", model.getSubject());
        Assert.assertEquals(Double.valueOf(1.0), model.getScore());
        Assert.assertEquals(Double.valueOf(3.0), model.getTotalMarks());
        Assert.assertEquals("1.0 / 3.0", String.format(Locale.US, "%.1f / %.1f", model.getScore(), model.getTotalMarks()));

        Assert.assertEquals(Integer.valueOf(1), model.getCorrectCount());
        Assert.assertEquals(Integer.valueOf(2), model.getWrongCount());
        Assert.assertEquals(Integer.valueOf(0), model.getUnansweredCount());

        Assert.assertEquals(3, model.getQuestionsReview().size());

        // Question 1
        TestResultModel.ReviewQuestion q1 = model.getQuestionsReview().get(0);
        Assert.assertEquals("SINGLE_MCQ", q1.getQuestionType());
        Assert.assertTrue(q1.isAnswered());
        Assert.assertTrue(q1.isCorrect());
        Assert.assertEquals(Double.valueOf(1.0), Double.valueOf(q1.getMarksAwarded()));

        // Question 2
        TestResultModel.ReviewQuestion q2 = model.getQuestionsReview().get(1);
        Assert.assertEquals("MULTI_MCQ", q2.getQuestionType());
        Assert.assertTrue(q2.isAnswered());
        Assert.assertFalse(q2.isCorrect());
        Assert.assertEquals(Double.valueOf(0.0), Double.valueOf(q2.getMarksAwarded()));

        // Question 3
        TestResultModel.ReviewQuestion q3 = model.getQuestionsReview().get(2);
        Assert.assertFalse(q3.isAnswered());
        Assert.assertFalse(q3.isCorrect());
        Assert.assertEquals(Double.valueOf(0.0), Double.valueOf(q3.getMarksAwarded()));
    }

    @Test
    public void testUnpublishedResultPrivacyConcealment() {
        String json = "{\n" +
                "  \"is_published\": false,\n" +
                "  \"attempt_id\": 11,\n" +
                "  \"test_id\": 5,\n" +
                "  \"title\": \"Midterm Exam\",\n" +
                "  \"subject\": \"Physics\",\n" +
                "  \"message\": \"Your assessment was submitted successfully. Results will be available after the administrator publishes them.\"\n" +
                "}";

        TestResultModel model = gson.fromJson(json, TestResultModel.class);
        Assert.assertNotNull(model);
        Assert.assertFalse(model.isPublished());
        Assert.assertNull(model.getScore());
        Assert.assertNull(model.getTotalMarks());
        Assert.assertNull(model.getPercentage());
        Assert.assertNull(model.getQuestionsReview());
        Assert.assertEquals("Midterm Exam", model.getTitle());
        Assert.assertEquals("Physics", model.getSubject());
        Assert.assertTrue(model.getMessage().contains("Results will be available after the administrator publishes them"));
    }
}
