package com.quizora.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Durable local store for attempt answers to survive app backgrounding,
 * process recreation, or network interruptions during active assessments.
 */
public class LocalAnswerStore {
    private static final String PREF_NAME = "quizora_local_answers";
    private static final Gson GSON = new Gson();

    public static class LocalAnswer {
        private int questionId;
        private List<Integer> selectedOptionIds;
        private boolean markedForReview;
        private long timestamp;
        private boolean isSynced;

        public LocalAnswer() {
            this.selectedOptionIds = new ArrayList<>();
        }

        public LocalAnswer(int questionId, List<Integer> selectedOptionIds, boolean markedForReview, boolean isSynced) {
            this.questionId = questionId;
            this.selectedOptionIds = selectedOptionIds != null ? new ArrayList<>(selectedOptionIds) : new ArrayList<>();
            this.markedForReview = markedForReview;
            this.timestamp = System.currentTimeMillis();
            this.isSynced = isSynced;
        }

        public int getQuestionId() {
            return questionId;
        }

        public void setQuestionId(int questionId) {
            this.questionId = questionId;
        }

        public List<Integer> getSelectedOptionIds() {
            return selectedOptionIds != null ? selectedOptionIds : new ArrayList<>();
        }

        public void setSelectedOptionIds(List<Integer> selectedOptionIds) {
            this.selectedOptionIds = selectedOptionIds;
        }

        public boolean isMarkedForReview() {
            return markedForReview;
        }

        public void setMarkedForReview(boolean markedForReview) {
            this.markedForReview = markedForReview;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }

        public boolean isSynced() {
            return isSynced;
        }

        public void setSynced(boolean synced) {
            isSynced = synced;
        }
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static String getAttemptKey(int attemptId) {
        return "attempt_" + attemptId;
    }

    public static synchronized Map<Integer, LocalAnswer> getLocalAnswers(Context context, int attemptId) {
        if (context == null || attemptId <= 0) {
            return new HashMap<>();
        }
        SharedPreferences prefs = getPrefs(context);
        String json = prefs.getString(getAttemptKey(attemptId), null);
        if (json == null || json.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            Type type = new TypeToken<Map<Integer, LocalAnswer>>() {}.getType();
            Map<Integer, LocalAnswer> map = GSON.fromJson(json, type);
            return map != null ? map : new HashMap<>();
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    public static synchronized void saveAnswerLocally(Context context, int attemptId, int questionId,
                                                      List<Integer> selectedOptionIds, boolean isMarkedForReview,
                                                      boolean isSynced) {
        if (context == null || attemptId <= 0 || questionId <= 0) {
            return;
        }
        Map<Integer, LocalAnswer> answers = getLocalAnswers(context, attemptId);
        LocalAnswer ans = new LocalAnswer(questionId, selectedOptionIds, isMarkedForReview, isSynced);
        answers.put(questionId, ans);

        SharedPreferences.Editor editor = getPrefs(context).edit();
        editor.putString(getAttemptKey(attemptId), GSON.toJson(answers));
        editor.apply();
    }

    public static synchronized void markAnswerSynced(Context context, int attemptId, int questionId, boolean isSynced) {
        if (context == null || attemptId <= 0 || questionId <= 0) {
            return;
        }
        Map<Integer, LocalAnswer> answers = getLocalAnswers(context, attemptId);
        LocalAnswer ans = answers.get(questionId);
        if (ans != null) {
            ans.setSynced(isSynced);
            SharedPreferences.Editor editor = getPrefs(context).edit();
            editor.putString(getAttemptKey(attemptId), GSON.toJson(answers));
            editor.apply();
        }
    }

    public static synchronized void clearAttempt(Context context, int attemptId) {
        if (context == null || attemptId <= 0) {
            return;
        }
        SharedPreferences.Editor editor = getPrefs(context).edit();
        editor.remove(getAttemptKey(attemptId));
        editor.apply();
    }
}
