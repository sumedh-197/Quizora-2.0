package com.quizora.app.utils;

import com.quizora.app.models.AdminAttemptModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Authoritative Competition Ranking Engine ("1, 2, 2, 4" standard).
 *
 * Rules:
 * 1. Only eligible completed submissions (SUBMITTED or TIMED_OUT with non-null score) receive a rank.
 * 2. Higher score receives a better (lower numeric) rank.
 * 3. Equal scores receive the exact same official rank.
 * 4. Subsequent rank skips by the number of tied contestants.
 * 5. Deterministic tie-breaking for visual sorting order without altering the official rank.
 * 6. Non-completed contestants (NOT_ATTEMPTED, IN_PROGRESS) receive NO rank (null).
 */
public final class RankingHelper {

    private RankingHelper() {}

    public static boolean isEligibleForRanking(AdminAttemptModel attempt) {
        if (attempt == null) return false;
        String status = attempt.getStatus();
        boolean isFinished = "SUBMITTED".equalsIgnoreCase(status)
                || "TIMED_OUT".equalsIgnoreCase(status)
                || "COMPLETED".equalsIgnoreCase(status);
        return isFinished && attempt.getScore() != null;
    }

    /**
     * Computes competition ranks for a list of attempts.
     * Ranks are assigned globally across all eligible completed attempts.
     */
    public static void computeCompetitionRanks(List<AdminAttemptModel> attempts) {
        if (attempts == null || attempts.isEmpty()) {
            return;
        }

        // Separate eligible completed attempts from others
        List<AdminAttemptModel> eligible = new ArrayList<>();
        List<AdminAttemptModel> nonEligible = new ArrayList<>();
        for (AdminAttemptModel a : attempts) {
            if (isEligibleForRanking(a)) {
                eligible.add(a);
            } else {
                a.setRank(null);
                nonEligible.add(a);
            }
        }

        // Sort eligible attempts descending by score, tie-break by submission time or name
        Collections.sort(eligible, (a1, a2) -> {
            double s1 = a1.getScore() != null ? a1.getScore() : 0.0;
            double s2 = a2.getScore() != null ? a2.getScore() : 0.0;
            if (Double.compare(s2, s1) != 0) {
                return Double.compare(s2, s1);
            }
            String t1 = a1.getSubmissionTime() != null ? a1.getSubmissionTime() : "";
            String t2 = a2.getSubmissionTime() != null ? a2.getSubmissionTime() : "";
            if (!t1.isEmpty() && !t2.isEmpty() && !t1.equals(t2)) {
                return t1.compareTo(t2); // earlier submission first
            }
            String n1 = a1.getFullName() != null ? a1.getFullName() : "";
            String n2 = a2.getFullName() != null ? a2.getFullName() : "";
            return n1.compareToIgnoreCase(n2);
        });

        int currentRank = 1;
        Double previousScore = null;
        int tiedCount = 0;

        for (int i = 0; i < eligible.size(); i++) {
            AdminAttemptModel current = eligible.get(i);
            double currentScore = current.getScore();

            if (previousScore != null && Double.compare(currentScore, previousScore) < 0) {
                currentRank += tiedCount;
                tiedCount = 0;
            }

            current.setRank(currentRank);
            tiedCount++;
            previousScore = currentScore;
        }

        // Sort non-eligible: IN_PROGRESS first, then NOT_ATTEMPTED alphabetically
        Collections.sort(nonEligible, (n1, n2) -> {
            boolean p1 = "IN_PROGRESS".equalsIgnoreCase(n1.getStatus());
            boolean p2 = "IN_PROGRESS".equalsIgnoreCase(n2.getStatus());
            if (p1 && !p2) return -1;
            if (!p1 && p2) return 1;
            String name1 = n1.getFullName() != null ? n1.getFullName() : "";
            String name2 = n2.getFullName() != null ? n2.getFullName() : "";
            return name1.compareToIgnoreCase(name2);
        });

        attempts.clear();
        attempts.addAll(eligible);
        attempts.addAll(nonEligible);
    }
}
