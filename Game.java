
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * One player's game of RankMatch. Holds the values entered, builds and
 * shuffles a deck, plays the game and keeps the dealt cards for the replay.
 * Also contains the input validation helpers.
 */
public class Game {
    public static final String[] RANKS =
            {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
    public static final String[] SUITS = {"Spades", "Hearts", "Diamonds", "Clubs"};
    public static final int MAX_NAME_LENGTH = 15;

    private final String playerName;
    private final String targetRank;
    private final int matchesRequired;
    private final int guess;
    private final List<String> dealt = new ArrayList<>(); // cards like "K of Hearts"
    private boolean played = false;

    public Game(String playerName, String targetRank, int matchesRequired, int guess) {
        if (!isValidMatches(matchesRequired)
                || !isValidGuess(guess, matchesRequired)
                || parseRank(targetRank) == null) {
            throw new IllegalArgumentException("Invalid game values");
        }
        this.playerName = playerName;
        this.targetRank = targetRank;
        this.matchesRequired = matchesRequired;
        this.guess = guess;
    }

    /**
     * The computer picks its own values. For the guess it uses the expected
     * number of cards: m matches of a rank in 52 cards is expected after
     * about m * 53 / 5 cards, with a small random wobble added.
     */
    public static Game computerGame(Random rng) {
        String rank = RANKS[rng.nextInt(RANKS.length)];
        int matches = 2 + rng.nextInt(3);
        int expected = (int) Math.round(matches * 53.0 / 5.0);
        int guess = expected + rng.nextInt(7) - 3;
        guess = Math.max(matches, Math.min(52, guess));
        return new Game("Computer", rank, matches, guess);
    }

    /** Shuffles a new 52 card deck (pass a SecureRandom, or a seeded Random for tests) and deals until enough matches. */
    public void play(Random rng) {
        if (played) throw new IllegalStateException("Already played");
        List<String> deck = new ArrayList<>();
        for (String suit : SUITS) {
            for (String rank : RANKS) {
                deck.add(rank + " of " + suit);
            }
        }
        Collections.shuffle(deck, rng);

        int count = 0;
        for (String card : deck) {
            if (count >= matchesRequired) break;
            dealt.add(card);
            if (rankOf(card).equals(targetRank)) count++;
        }
        played = true;
    }

    private static String rankOf(String card) {
        return card.substring(0, card.indexOf(" of "));
    }

    public int getCardsDealt() { return dealt.size(); }

    /** (guess - cards dealt) / matches, rounded to one decimal place. */
    public double getScore() {
        double raw = (guess - dealt.size()) / (double) matchesRequired;
        return Math.round(raw * 10) / 10.0;
    }

    public String getPlayerName() { return playerName; }
    public String getTargetRank() { return targetRank; }
    public int getMatchesRequired() { return matchesRequired; }
    public int getGuess() { return guess; }
    public List<String> getDealt() { return new ArrayList<>(dealt); }

    /** Builds the text for the replay: inputs, every card and the score. */
    public String replay() {
        StringBuilder sb = new StringBuilder();
        sb.append("Player name: ").append(playerName).append("\n");
        sb.append("Rank to search for: ").append(targetRank).append("\n");
        sb.append("Number of matches required: ").append(matchesRequired).append("\n");
        sb.append("Guess for number of cards: ").append(guess).append("\n\n");
        sb.append(String.format("%-4s %-18s %-8s %s%n", "No.", "Card dealt", "Matches", "Comment"));
        int count = 0;
        for (int i = 0; i < dealt.size(); i++) {
            String c = dealt.get(i);
            String comment;
            if (rankOf(c).equals(targetRank)) {
                count++;
                comment = "Matches the rank, count goes up";
                if (count == matchesRequired) comment += " - all found, game ends";
            } else {
                comment = "No match (looking for " + targetRank + "), count stays at " + count;
            }
            sb.append(String.format("%-4d %-18s %-8d %s%n", i + 1, c, count, comment));
        }
        sb.append("\nCards dealt: ").append(dealt.size()).append("\n");
        sb.append("Difference between guess and cards dealt: ")
                .append(guess).append(" - ").append(dealt.size())
                .append(" = ").append(guess - dealt.size()).append("\n");
        sb.append("Final score: ").append(guess - dealt.size()).append(" / ")
                .append(matchesRequired).append(" = ").append(String.format("%.1f", getScore())).append("\n");
        return sb.toString();
    }

    // ---------- validation helpers ----------

    /** Letters, digits, spaces, '-' and '_' only, so commas/newlines can't break the score file. */
    public static boolean isValidName(String name) {
        if (name == null) return false;
        return name.matches("[A-Za-z0-9 _-]{1," + MAX_NAME_LENGTH + "}")
                && !name.trim().isEmpty();
    }

    /** Case-insensitive check for the special computer player. */
    public static boolean isComputer(String name) {
        return name != null && name.trim().equalsIgnoreCase("Computer");
    }

    /** Returns the standard form of the rank (e.g. "k" -> "K") or null if invalid. */
    public static String parseRank(String text) {
        if (text == null) return null;
        String t = text.trim().toUpperCase();
        for (String r : RANKS) {
            if (r.equals(t)) return r;
        }
        return null;
    }

    public static boolean isValidMatches(int m) {
        return m >= 2 && m <= 4;
    }

    /** At least the number of matches, and at most 52 (the deck size). */
    public static boolean isValidGuess(int guess, int matches) {
        return guess >= matches && guess <= 52;
    }

    /** Parses an int, returns -1 if the text isn't a number. */
    public static int parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            return -1;
        }
    }
}



