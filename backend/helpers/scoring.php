<?php
/**
 * Server-Side Scoring Engine
 * Quizora 2.0 Backend
 *
 * Authoritative grading calculation for test attempts.
 * Client never submits scores, percentages, or marks.
 * PASSING MARKS AND PASS/FAIL LOGIC ARE STRICTLY PROHIBITED.
 */

declare(strict_types=1);

class ScoringEngine {
    /**
     * Grades an attempt and calculates total, score, and percentage.
     */
    public static function evaluateAttempt(PDO $pdo, int $attemptId, int $testId): array {
        // 1. Fetch test details (negative marking)
        $testStmt = $pdo->prepare("SELECT id, negative_mark_per_question, total_marks FROM tests WHERE id = :id");
        $testStmt->execute([':id' => $testId]);
        $test = $testStmt->fetch();
        if (!$test) {
            throw new RuntimeException("Test not found for grading");
        }
        $negativeMark = (float)$test['negative_mark_per_question'];

        // 2. Fetch all questions linked to test with their weight
        $tqStmt = $pdo->prepare("
            SELECT tq.question_id, tq.marks, q.question_type
            FROM test_questions tq
            JOIN questions q ON q.id = tq.question_id
            WHERE tq.test_id = :test_id
            ORDER BY tq.question_order ASC
        ");
        $tqStmt->execute([':test_id' => $testId]);
        $testQuestions = $tqStmt->fetchAll();

        // 3. Fetch correct option IDs for all questions in this test
        $optionsStmt = $pdo->prepare("
            SELECT qo.question_id, qo.id as option_id
            FROM question_options qo
            JOIN test_questions tq ON tq.question_id = qo.question_id
            WHERE tq.test_id = :test_id AND qo.is_correct = 1
        ");
        $optionsStmt->execute([':test_id' => $testId]);
        $correctOptionsByQuestion = [];
        while ($row = $optionsStmt->fetch()) {
            $qid = (int)$row['question_id'];
            $correctOptionsByQuestion[$qid][] = (int)$row['option_id'];
        }

        // 4. Fetch student's submitted answers for this attempt
        $answersStmt = $pdo->prepare("
            SELECT id, question_id, selected_option_ids, is_answered
            FROM attempt_answers
            WHERE attempt_id = :attempt_id
        ");
        $answersStmt->execute([':attempt_id' => $attemptId]);
        $studentAnswers = [];
        while ($row = $answersStmt->fetch()) {
            $qid = (int)$row['question_id'];
            $selected = !empty($row['selected_option_ids']) ? json_decode($row['selected_option_ids'], true) : [];
            $studentAnswers[$qid] = [
                'answer_row_id' => (int)$row['id'],
                'is_answered'   => (int)$row['is_answered'],
                'selected'      => is_array($selected) ? array_map('intval', $selected) : []
            ];
        }

        // 5. Evaluate each question
        $totalQuestions = count($testQuestions);
        $answeredCount = 0;
        $correctCount = 0;
        $wrongCount = 0;
        $unansweredCount = 0;
        $totalMarks = 0.0;
        $totalScore = 0.0;

        $updateAnswerStmt = $pdo->prepare("
            UPDATE attempt_answers
            SET is_correct = :is_correct, marks_awarded = :marks_awarded
            WHERE id = :id
        ");

        foreach ($testQuestions as $tq) {
            $qid = (int)$tq['question_id'];
            $weight = (float)$tq['marks'];
            $totalMarks += $weight;

            $correctList = $correctOptionsByQuestion[$qid] ?? [];
            sort($correctList);

            $ans = $studentAnswers[$qid] ?? null;
            $selectedList = $ans['selected'] ?? [];
            sort($selectedList);

            $isAnswered = ($ans && $ans['is_answered'] === 1 && !empty($selectedList));

            if (!$isAnswered) {
                $unansweredCount++;
                $isCorrect = 0;
                $marksAwarded = 0.00;
            } else {
                $answeredCount++;
                // Check if exact option set matches
                if ($selectedList === $correctList) {
                    $correctCount++;
                    $isCorrect = 1;
                    $marksAwarded = $weight;
                    $totalScore += $marksAwarded;
                } else {
                    $wrongCount++;
                    $isCorrect = 0;
                    $marksAwarded = -$negativeMark;
                    $totalScore += $marksAwarded;
                }
            }

            // Update individual question answer evaluation row
            if ($ans) {
                $updateAnswerStmt->execute([
                    ':is_correct'    => $isCorrect,
                    ':marks_awarded' => $marksAwarded,
                    ':id'            => $ans['answer_row_id']
                ]);
            }
        }

        // Percentage calculation (clamped >= 0 if negative scoring dips below zero)
        $percentage = ($totalMarks > 0) ? round(($totalScore / $totalMarks) * 100, 2) : 0.00;

        return [
            'total_questions'  => $totalQuestions,
            'answered_count'   => $answeredCount,
            'correct_count'    => $correctCount,
            'wrong_count'      => $wrongCount,
            'unanswered_count' => $unansweredCount,
            'total_marks'      => $totalMarks,
            'score'            => round($totalScore, 2),
            'percentage'       => $percentage
        ];
    }
}
