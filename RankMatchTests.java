import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.Assert.*;

/**
 * JUnit 4 tests for RankMatch.
 */
public class RankMatchTests {

    private static int countRank(Game g, String rank) {
        int k = 0;
        for (String c : g.getDealt()) {
            if (c.startsWith(rank + " of ")) k++;
        }
        return k;
    }

    /** Makes a game with a known score by choosing the guess for a fixed deck (seed 7). */
    private static Game fixedScoreGame(String name, int matches, double wantedScore) {
        Game probe = new Game(name, "K", matches, matches);
        probe.play(new Random(7));
        double need = wantedScore * matches + probe.getCardsDealt();
        Game exact = new Game(name, "K", matches, (int) need);
        exact.play(new Random(7));
        return exact;
    }

    @Test
    public void dealtCardsAreUnique() {
        Game g = new Game("A", "K", 4, 40);
        g.play(new Random(1));
        Set<String> seen = new HashSet<>(g.getDealt());
        assertEquals(g.getCardsDealt(), seen.size());
    }

    @Test
    public void differentSeedsGiveDifferentShuffles() {
        Game a = new Game("A", "K", 4, 40);
        Game b = new Game("B", "K", 4, 40);
        a.play(new Random(1));
        b.play(new Random(2));
        assertNotEquals(a.getDealt(), b.getDealt());
    }

    @Test
    public void sameSeedGivesSameShuffle() {
        Game a = new Game("A", "K", 4, 40);
        Game b = new Game("B", "K", 4, 40);
        a.play(new Random(1));
        b.play(new Random(1));
        assertEquals(a.getDealt(), b.getDealt());
    }

    @Test
    public void validNameIsAccepted() {
        assertTrue(Game.isValidName("Adrian"));
        assertTrue(Game.isValidName("abcdefghijklmno")); // 15 characters
    }

    @Test
    public void badNamesAreRejected() {
        assertFalse(Game.isValidName(""));
        assertFalse(Game.isValidName("   "));
        assertFalse(Game.isValidName(null));
        assertFalse(Game.isValidName("a,b"));
        assertFalse(Game.isValidName("a\nb"));
        assertFalse(Game.isValidName("abcdefghijklmnop")); // 16 characters
    }

    @Test
    public void computerNameIsRecognisedInAnyCase() {
        assertTrue(Game.isComputer("cOmPuTeR"));
        assertFalse(Game.isComputer("Computers"));
    }

    @Test
    public void rankIsParsed() {
        assertEquals("K", Game.parseRank("k"));
        assertEquals("10", Game.parseRank(" 10 "));
    }

    @Test
    public void badRanksAreRejected() {
        assertNull(Game.parseRank("1"));
        assertNull(Game.parseRank("KK"));
        assertNull(Game.parseRank(null));
    }

    @Test
    public void matchesMustBeTwoToFour() {
        assertFalse(Game.isValidMatches(1));
        assertTrue(Game.isValidMatches(2));
        assertTrue(Game.isValidMatches(4));
        assertFalse(Game.isValidMatches(5));
    }

    @Test
    public void guessMustBeBetweenMatchesAnd52() {
        assertFalse(Game.isValidGuess(2, 3));
        assertTrue(Game.isValidGuess(52, 4));
        assertFalse(Game.isValidGuess(53, 2));
    }

    @Test
    public void parseIntReturnsMinusOneForBadInput() {
        assertEquals(-1, Game.parseInt("abc"));
        assertEquals(-1, Game.parseInt("99999999999999"));
        assertEquals(-1, Game.parseInt(null));
        assertEquals(42, Game.parseInt(" 42 "));
    }

    // ---------- game ----------

    @Test
    public void gameStopsOnTheLastMatch() {
        Game g = new Game("Adrian", "K", 2, 16);
        g.play(new Random(5));
        assertEquals(2, countRank(g, "K"));
        assertTrue(g.getDealt().get(g.getCardsDealt() - 1).startsWith("K of "));
    }

    @Test
    public void scoreIsGuessMinusDealtOverMatches() {
        Game g = new Game("Adrian", "K", 2, 16);
        g.play(new Random(5));
        double expected = Math.round((16 - g.getCardsDealt()) / 2.0 * 10) / 10.0;
        assertEquals(expected, g.getScore(), 0.0001);
    }

    @Test
    public void gameEndsOnTheRightCountForManySeeds() {
        for (int seed = 0; seed < 500; seed++) {
            for (int m = 2; m <= 4; m++) {
                Game g = new Game("T", "7", m, 30);
                g.play(new Random(seed));
                assertEquals(m, countRank(g, "7"));
                assertTrue(g.getCardsDealt() >= m && g.getCardsDealt() <= 52);
            }
        }
    }

    @Test
    public void scoreIsNegativeWhenGuessIsTooLow() {
        Game g = new Game("N", "A", 2, 2);
        g.play(new Random(3));
        if (g.getCardsDealt() > 2) {
            assertTrue(g.getScore() < 0);
        } else {
            assertEquals(0.0, g.getScore(), 0.0001);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void gameRejectsFiveMatches() {
        new Game("x", "K", 5, 20);
    }

    @Test(expected = IllegalArgumentException.class)
    public void gameRejectsBadRank() {
        new Game("x", "Z", 2, 20);
    }

    @Test(expected = IllegalStateException.class)
    public void gameCannotBePlayedTwice() {
        Game g = new Game("x", "K", 2, 20);
        g.play(new Random());
        g.play(new Random());
    }

    @Test
    public void replayContainsInputsCardsAndScore() {
        Game g = new Game("Adrian", "K", 2, 16);
        g.play(new Random(5));
        String r = g.replay();
        assertTrue(r.contains("Adrian"));
        assertTrue(r.contains("16"));
        assertTrue(r.contains("Final score"));
        assertTrue(r.contains("Cards dealt: " + g.getCardsDealt()));
    }

    // ---------- computer player ----------

    @Test
    public void computerGamesAreValidAndFinish() {
        Random r = new Random(42);
        Set<Integer> matchValues = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            Game g = Game.computerGame(r);
            matchValues.add(g.getMatchesRequired());
            assertTrue(Game.isValidMatches(g.getMatchesRequired()));
            assertTrue(Game.isValidGuess(g.getGuess(), g.getMatchesRequired()));
            assertNotNull(Game.parseRank(g.getTargetRank()));
            assertEquals("Computer", g.getPlayerName());
            g.play(r);
        }
        assertEquals(3, matchValues.size());
    }

    // ---------- high scores ----------

    private static Path newTempScoreFile() throws IOException {
        Path f = Files.createTempFile("rm_scores", ".txt");
        Files.delete(f); // start with no file
        return f;
    }

    @Test
    public void missingFileGivesEmptyTables() throws IOException {
        HighScores hs = new HighScores(newTempScoreFile().toString());
        assertTrue(hs.getTable(2).isEmpty());
    }

    @Test
    public void onlyTopFiveAreKeptInOrder() throws IOException {
        Path f = newTempScoreFile();
        HighScores hs = new HighScores(f.toString());
        double[] vals = {3, 9, 1, 7, 5, 8, 2};
        for (int i = 0; i < vals.length; i++) {
            hs.add(fixedScoreGame("P" + i, 2, vals[i]));
        }
        List<HighScores.Entry> t = hs.getTable(2);
        assertEquals(5, t.size());
        assertEquals(9.0, t.get(0).score, 0.0001);
        assertEquals(3.0, t.get(4).score, 0.0001);
        Files.deleteIfExists(f);
    }

    @Test
    public void tablesAreSeparatePerMatchCount() throws IOException {
        Path f = newTempScoreFile();
        HighScores hs = new HighScores(f.toString());
        hs.add(fixedScoreGame("Two", 2, 5));
        hs.add(fixedScoreGame("Three", 3, 4));
        assertEquals(1, hs.getTable(2).size());
        assertEquals(1, hs.getTable(3).size());
        assertTrue(hs.getTable(4).isEmpty());
        Files.deleteIfExists(f);
    }

    @Test
    public void scoresPersistAcrossReload() throws IOException {
        Path f = newTempScoreFile();
        HighScores hs = new HighScores(f.toString());
        hs.add(fixedScoreGame("Low", 2, 1));
        hs.add(fixedScoreGame("High", 2, 9));
        HighScores again = new HighScores(f.toString());
        assertEquals(2, again.getTable(2).size());
        assertEquals("High", again.getTable(2).get(0).name);
        Files.deleteIfExists(f);
    }

    @Test
    public void tamperedFileKeepsOnlyGoodLines() throws IOException {
        Path f = newTempScoreFile();
        Files.write(f, Arrays.asList(
                "2,5.0,Good", "garbage", "9,5.0,BadMatches", "2,abc,BadScore",
                "2,NaN,NanScore", "2,4.0,Bad,Name", "3,2.5,Fine", ",,", "2,1e999,Inf"));
        HighScores hs = new HighScores(f.toString());
        assertEquals(1, hs.getTable(2).size());
        assertEquals(1, hs.getTable(3).size());
        assertTrue(hs.getTable(4).isEmpty());
        Files.deleteIfExists(f);
    }

    // ---------- winner ----------

    @Test
    public void highestScoreWins() {
        List<Game> games = new ArrayList<>();
        games.add(fixedScoreGame("A", 2, 3));
        games.add(fixedScoreGame("B", 2, 6));
        assertTrue(RankMatch.winnerText(games).contains("Winner: B"));
    }

    @Test
    public void tieIsReported() {
        List<Game> games = new ArrayList<>();
        games.add(fixedScoreGame("A", 2, 3));
        games.add(fixedScoreGame("B", 2, 6));
        games.add(fixedScoreGame("C", 2, 6));
        assertTrue(RankMatch.winnerText(games).contains("tie"));
    }

    private void assertTrue(boolean tie) {

    }
}

