import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * High score tables, one list for each number of matches (2, 3 and 4).
 * Stored in a text file with one entry per line: matches,score,name
 * Only the top 5 of each table are kept.
 */
public class HighScores {
    public static final int TABLE_SIZE = 5;
    private static final int MAX_LINES = 1000; // don't read huge/tampered files

    /** One row in a table. */
    public static class Entry {
        public final String name;
        public final double score;
        public Entry(String name, double score) {
            this.name = name;
            this.score = score;
        }
    }

    private final Path file;
    // index 0 = 2 matches, 1 = 3 matches, 2 = 4 matches
    private final List<List<Entry>> tables = new ArrayList<>();

    public HighScores(String filename) {
        this.file = Paths.get(filename);
        for (int i = 0; i < 3; i++) tables.add(new ArrayList<>());
        load();
    }

    /** Reads the file. Bad lines are skipped instead of crashing the game. */
    private void load() {
        if (!Files.exists(file)) return;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size() && i < MAX_LINES; i++) {
                String[] parts = lines.get(i).split(",", 3);
                if (parts.length != 3) continue;
                int matches = Game.parseInt(parts[0]);
                if (!Game.isValidMatches(matches)) continue;
                double score;
                try {
                    score = Double.parseDouble(parts[1].trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (Double.isNaN(score) || Double.isInfinite(score)) continue;
                String name = parts[2];
                if (!Game.isValidName(name)) continue;
                addToTable(matches, name, score);
            }
        } catch (IOException e) {
            System.out.println("Warning: could not read high score file, starting empty.");
        }
    }

    /** Inserts in score order and trims to the top 5. */
    private void addToTable(int matches, String name, double score) {
        List<Entry> t = tables.get(matches - 2);
        int pos = 0;
        // '>=' on the existing entry means older scores win a tie
        while (pos < t.size() && t.get(pos).score >= score) pos++;
        t.add(pos, new Entry(name, score));
        while (t.size() > TABLE_SIZE) t.remove(t.size() - 1);
    }

    /** Adds a finished game and saves the file. */
    public void add(Game g) {
        addToTable(g.getMatchesRequired(), g.getPlayerName(), g.getScore());
        save();
    }

    public List<Entry> getTable(int matches) {
        return new ArrayList<>(tables.get(matches - 2));
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        for (int m = 2; m <= 4; m++) {
            for (Entry e : tables.get(m - 2)) {
                lines.add(m + "," + e.score + "," + e.name);
            }
        }
        try {
            // write to a temp file first so a crash can't leave half a file
            Path tmp = Paths.get(file.toString() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.out.println("Warning: could not save high scores.");
        }
    }

    public String display() {
        StringBuilder sb = new StringBuilder();
        for (int m = 2; m <= 4; m++) {
            sb.append("--- High scores: ").append(m).append(" matches ---\n");
            List<Entry> t = tables.get(m - 2);
            if (t.isEmpty()) sb.append("  (no scores yet)\n");
            for (int i = 0; i < t.size(); i++) {
                sb.append(String.format("  %d. %-15s %6.1f%n", i + 1, t.get(i).name, t.get(i).score));
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}

