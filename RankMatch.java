
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class RankMatch {
    private static final Scanner in = new Scanner(System.in);
    private static final SecureRandom rng = new SecureRandom();

    public static void main(String[] args) {
        HighScores scores = new HighScores("highscores.txt");
        System.out.println("RankMatch");
        System.out.println("Predict how many cards must be dealt to find a chosen number of a chosen rank.\n");
        try {
            boolean again = true;
            while (again) {
                playRound(scores);
                again = askYesNo("Play another game?");
            }
        } catch (java.util.NoSuchElementException e) {
            System.out.println("\nInput ended, goodbye.");
            return;
        }
        System.out.println("Thanks for playing!");
    }

    private static void playRound(HighScores scores) {
        int players = askNumber("How many players (1-4)? ", 1, 4);
        List<Game> games = new ArrayList<>();

        // players take their turns one after another, each with a new shuffled deck
        for (int p = 1; p <= players; p++) {
            System.out.println("\n--- Player " + p + " ---");
            String name = askName();
            Game g;
            if (Game.isComputer(name)) {
                g = Game.computerGame(rng);
                System.out.println("Computer chose rank " + g.getTargetRank() + ", "
                        + g.getMatchesRequired() + " matches, guess " + g.getGuess() + ".");
            } else {
                int matches = askNumber("Number of matches required (2, 3 or 4): ", 2, 4);
                String rank = askRank();
                int guess = askNumber("Your guess for the number of cards needed ("
                        + matches + "-52): ", matches, 52);
                g = new Game(name, rank, matches, guess);
            }
            g.play(rng);
            System.out.println("Cards dealt: " + g.getCardsDealt());
            System.out.println("Difference between guess and cards dealt: "
                    + g.getGuess() + " - " + g.getCardsDealt() + " = "
                    + (g.getGuess() - g.getCardsDealt()));
            System.out.printf("Final score: %.1f%n", g.getScore());
            games.add(g);
        }

        System.out.println("\n=== Results ===");
        for (Game g : games) {
            System.out.printf("%-15s %6.1f%n", g.getPlayerName(), g.getScore());
        }
        if (players > 1) System.out.println(winnerText(games));

        // save scores once everyone has played
        for (Game g : games) scores.add(g);

        if (askYesNo("\nView the high score table?")) {
            System.out.println();
            System.out.print(scores.display());
        }
        if (askYesNo("View a replay?")) {
            for (Game g : games) {
                System.out.println("\n===== Replay: " + g.getPlayerName() + " =====");
                System.out.print(g.replay());
            }
            System.out.println();
        }
    }

    /** Highest score wins; if there is a tie everyone on the top score is named. */
    public static String winnerText(List<Game> games) {
        double best = Double.NEGATIVE_INFINITY;
        for (Game g : games) best = Math.max(best, g.getScore());
        List<String> winners = new ArrayList<>();
        for (Game g : games) {
            if (g.getScore() == best) winners.add(g.getPlayerName());
        }
        if (winners.size() == 1) {
            return "Winner: " + winners.get(0) + " with " + String.format("%.1f", best);
        }
        return "It's a tie between " + String.join(" and ", winners)
                + " with " + String.format("%.1f", best);
    }

    private static String askName() {
        while (true) {
            System.out.print("Enter your name (or 'Computer'): ");
            String name = in.nextLine().trim();
            if (Game.isValidName(name)) return name;
            System.out.println("Names can be 1-" + Game.MAX_NAME_LENGTH
                    + " characters: letters, numbers, spaces, - and _ only.");
        }
    }

    private static String askRank() {
        while (true) {
            System.out.print("Rank to search for (A, 2-10, J, Q, K): ");
            String r = Game.parseRank(in.nextLine());
            if (r != null) return r;
            System.out.println("That isn't a valid rank.");
        }
    }

    private static int askNumber(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            int n = Game.parseInt(in.nextLine());
            if (n >= min && n <= max) return n;
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    private static boolean askYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String s = in.nextLine().trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.println("Please enter y or n.");
        }
    }
}
