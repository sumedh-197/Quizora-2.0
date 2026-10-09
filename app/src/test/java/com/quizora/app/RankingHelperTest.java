package com.quizora.app;

import com.quizora.app.models.AdminAttemptModel;
import com.quizora.app.utils.RankingHelper;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RankingHelperTest {

    @Test
    public void testCompetitionRanking_StandardTieBreaking() {
        // Example from prompt:
        // Student A = 95 -> Rank 1
        // Student B = 90 -> Rank 2
        // Student C = 90 -> Rank 2
        // Student D = 80 -> Rank 4
        List<AdminAttemptModel> attempts = new ArrayList<>();

        AdminAttemptModel a = new AdminAttemptModel();
        a.setAttemptId(1);
        a.setFirstName("Student");
        a.setLastName("A");
        a.setStatus("SUBMITTED");
        a.setScore(95.0);

        AdminAttemptModel b = new AdminAttemptModel();
        b.setAttemptId(2);
        b.setFirstName("Student");
        b.setLastName("B");
        b.setStatus("SUBMITTED");
        b.setScore(90.0);

        AdminAttemptModel c = new AdminAttemptModel();
        c.setAttemptId(3);
        c.setFirstName("Student");
        c.setLastName("C");
        c.setStatus("SUBMITTED");
        c.setScore(90.0);

        AdminAttemptModel d = new AdminAttemptModel();
        d.setAttemptId(4);
        d.setFirstName("Student");
        d.setLastName("D");
        d.setStatus("SUBMITTED");
        d.setScore(80.0);

        attempts.add(d);
        attempts.add(b);
        attempts.add(a);
        attempts.add(c);

        RankingHelper.computeCompetitionRanks(attempts);

        Assert.assertEquals(Integer.valueOf(1), a.getRank());
        Assert.assertEquals(Integer.valueOf(2), b.getRank());
        Assert.assertEquals(Integer.valueOf(2), c.getRank());
        Assert.assertEquals(Integer.valueOf(4), d.getRank());
    }

    @Test
    public void testCompetitionRanking_TripleTie() {
        // A = 100 -> Rank 1
        // B = 85  -> Rank 2
        // C = 85  -> Rank 2
        // D = 85  -> Rank 2
        // E = 70  -> Rank 5
        List<AdminAttemptModel> attempts = new ArrayList<>();

        AdminAttemptModel a = createAttempt(1, "A", "SUBMITTED", 100.0);
        AdminAttemptModel b = createAttempt(2, "B", "SUBMITTED", 85.0);
        AdminAttemptModel c = createAttempt(3, "C", "SUBMITTED", 85.0);
        AdminAttemptModel d = createAttempt(4, "D", "TIMED_OUT", 85.0);
        AdminAttemptModel e = createAttempt(5, "E", "SUBMITTED", 70.0);

        attempts.add(a);
        attempts.add(b);
        attempts.add(c);
        attempts.add(d);
        attempts.add(e);

        RankingHelper.computeCompetitionRanks(attempts);

        Assert.assertEquals(Integer.valueOf(1), a.getRank());
        Assert.assertEquals(Integer.valueOf(2), b.getRank());
        Assert.assertEquals(Integer.valueOf(2), c.getRank());
        Assert.assertEquals(Integer.valueOf(2), d.getRank());
        Assert.assertEquals(Integer.valueOf(5), e.getRank());
    }

    @Test
    public void testCompetitionRanking_NonCompletedHaveNoRank() {
        List<AdminAttemptModel> attempts = new ArrayList<>();

        AdminAttemptModel a = createAttempt(1, "CompletedStudent", "SUBMITTED", 92.0);
        AdminAttemptModel b = createAttempt(2, "InProgressStudent", "IN_PROGRESS", 50.0);
        AdminAttemptModel c = createAttempt(3, "NotAttemptedStudent", "NOT_ATTEMPTED", null);

        attempts.add(a);
        attempts.add(b);
        attempts.add(c);

        RankingHelper.computeCompetitionRanks(attempts);

        Assert.assertEquals(Integer.valueOf(1), a.getRank());
        Assert.assertNull(b.getRank());
        Assert.assertNull(c.getRank());
    }

    @Test
    public void testCompetitionRanking_EmptyAndNullSafe() {
        RankingHelper.computeCompetitionRanks(null);
        RankingHelper.computeCompetitionRanks(new ArrayList<>());
    }

    private AdminAttemptModel createAttempt(int id, String name, String status, Double score) {
        AdminAttemptModel m = new AdminAttemptModel();
        m.setAttemptId(id);
        m.setFirstName(name);
        m.setLastName("Test");
        m.setStatus(status);
        m.setScore(score);
        return m;
    }
}
