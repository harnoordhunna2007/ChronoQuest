/** 08-12-2026: Core Java concepts demonstrated with ChronoQuest story and player data. */
import java.util.*;

/** Short, readable examples used to support a viva explanation of core Java foundations. */
public class SyllabusConcepts {
    private static int demonstrationsRun = 0; // static field shared by all instances

    public static void show() {
        demonstrationsRun++;
        System.out.println("\n========== JAVA CONCEPTS USED IN CHRONOQUEST ==========");

        String pooled = "ChronoQuest";
        String samePooled = "ChronoQuest";
        String separatelyCreated = new String("ChronoQuest");
        System.out.println("String pool: pooled == samePooled: " + (pooled == samePooled));
        System.out.println("String immutability: equals() is " + pooled.equals(separatelyCreated)
                + ", but pooled == new String(...) is " + (pooled == separatelyCreated));

        StringBuilder story = new StringBuilder("The Lost Timeline");
        story.append(" -> The Clockmaker's Secret");
        StringBuffer sharedText = new StringBuffer("Chrono Core");
        sharedText.append(" restored");
        System.out.println("StringBuilder (mutable): " + story);
        System.out.println("StringBuffer (synchronized mutable text): " + sharedText);

        Integer boxedScore = Integer.valueOf("250"); // parsing and boxing
        int primitiveScore = boxedScore.intValue();  // unboxing
        Double boxedAccuracy = Double.valueOf(92.5);
        System.out.println("Wrapper conversions: Integer " + boxedScore + " -> int " + primitiveScore
                + ", Double " + boxedAccuracy);

        int[][] roomChallengePlan = {{3,3,3,3}, {4,4,4,4}, {5,5,5,5}};
        System.out.println("2D array [level][room] sample: Level 2, Room 3 has "
                + roomChallengePlan[1][2] + " challenge choices.");

        // Demonstrate constructors, this, static and encapsulated state with a tiny model.
        DemoBadge badge = new DemoBadge("Chrono Detective");
        System.out.println("Constructor/this/encapsulation: " + badge.getTitle()
                + " | demonstrations run: " + demonstrationsRun);

        System.out.println("Inheritance: Puzzle extends abstract GameChallenge.");
        System.out.println("Abstraction/interface: GameChallenge is abstract; Hintable defines getHint().");
        System.out.println("Polymorphism: Puzzle overrides getChallengeCategory().");

        // Checked exception, throw/throws, propagation and multi-catch.
        try {
            validateChallengeAnswer("");
        } catch (InvalidGameInputException | IllegalArgumentException ex) {
            System.out.println("Checked/unchecked exception handled: " + ex.getMessage());
        } finally {
            System.out.println("finally: validation resources/state are safely completed.");
        }
        try {
            validateChallengeAnswer("x".repeat(101));
        } catch (InvalidGameInputException | IllegalArgumentException ex) {
            System.out.println("Unchecked validation exception demonstrated: " + ex.getClass().getSimpleName());
        }
    }

    private static void validateChallengeAnswer(String answer) throws InvalidGameInputException {
        if (answer == null || answer.trim().isEmpty()) {
            throw new InvalidGameInputException("A challenge answer must not be empty.");
        }
        if (answer.length() > 100) {
            throw new IllegalArgumentException("A challenge answer is unexpectedly long.");
        }
    }

    private static class DemoBadge {
        private final String title;
        DemoBadge(String title) { this.title = title; }
        String getTitle() { return title; }
    }
}