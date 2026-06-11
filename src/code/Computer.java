package code;

import java.awt.*;
import java.io.*;
import java.util.*;

public class Computer {

    static int[] nowclick = new int[2];
    static int xx = 0;
    static int yy = 0;

    private static final String LEARNING_FILE = System.getProperty("user.dir") + File.separator
            + "src" + File.separator + "resource" + File.separator + "AI_LEARNING.txt";

    private static HashMap<String, HashMap<String, Double>> learningData = new HashMap<>();

    private static ArrayList<MoveRecord> currentGameMoves = new ArrayList<>();

    private static int blackEatBefore = 0;
    private static int whiteEatBefore = 0;

    private static final double WIN_BONUS = 2.0;
    private static final double LOSE_PENALTY = -1.5;
    private static final double EAT_BONUS = 1.0;
    private static final double EATEN_PENALTY = -0.8;
    private static final double LEARNING_RATE = 0.3;

    static {
        loadLearningData();
    }

    public static class MoveRecord {
        String boardFeature;
        String move;
        boolean causedEat;
        boolean causedBeEaten;

        public MoveRecord(String boardFeature, String move) {
            this.boardFeature = boardFeature;
            this.move = move;
            this.causedEat = false;
            this.causedBeEaten = false;
        }
    }

    private static String extractBoardFeature(int[][] chessMap) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                int v = chessMap[i][j];
                if (v == 3) v = 1;
                if (v == 4) v = 2;
                sb.append(v);
            }
        }
        return sb.toString();
    }

    private static String encodeMove(int fromRow, int fromCol, int toRow, int toCol) {
        return fromRow + "," + fromCol + "," + toRow + "," + toCol;
    }

    private static int[] decodeMove(String move) {
        String[] parts = move.split(",");
        return new int[]{
                Integer.parseInt(parts[0]),
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2]),
                Integer.parseInt(parts[3])
        };
    }

    private static int[][] deepCopyBoard(int[][] chessMap) {
        int[][] copy = new int[4][4];
        for (int i = 0; i < 4; i++) {
            System.arraycopy(chessMap[i], 0, copy[i], 0, 4);
        }
        return copy;
    }

    public static void loadLearningData() {
        learningData.clear();
        File f = new File(LEARNING_FILE);
        if (!f.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f)))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|");
                if (parts.length >= 3) {
                    String feature = parts[0];
                    String move = parts[1];
                    double score = Double.parseDouble(parts[2]);
                    learningData.computeIfAbsent(feature, k -> new HashMap<>()).put(move, score);
                }
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    public static void saveLearningData() {
        File f = new File(LEARNING_FILE);
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f)))) {
            for (Map.Entry<String, HashMap<String, Double>> featureEntry : learningData.entrySet()) {
                String feature = featureEntry.getKey();
                for (Map.Entry<String, Double> moveEntry : featureEntry.getValue().entrySet()) {
                    bw.write(feature + "|" + moveEntry.getKey() + "|" + moveEntry.getValue());
                    bw.newLine();
                }
            }
            bw.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void startNewGame(int blackEat, int whiteEat) {
        currentGameMoves.clear();
        blackEatBefore = blackEat;
        whiteEatBefore = whiteEat;
    }

    private static void recordMove(String boardFeature, String move) {
        currentGameMoves.add(new MoveRecord(boardFeature, move));
    }

    public static void notifyAteChess() {
        if (!currentGameMoves.isEmpty()) {
            currentGameMoves.get(currentGameMoves.size() - 1).causedEat = true;
        }
    }

    public static void notifyGotEaten() {
        if (!currentGameMoves.isEmpty()) {
            currentGameMoves.get(currentGameMoves.size() - 1).causedBeEaten = true;
        }
    }

    public static void endGameAndLearn(int winner, int blackEat, int whiteEat) {
        double globalDelta = 0;
        if (winner == 1) {
            globalDelta = WIN_BONUS;
        } else if (winner == 2) {
            globalDelta = LOSE_PENALTY;
        }

        for (MoveRecord record : currentGameMoves) {
            double delta = globalDelta;
            if (record.causedEat) delta += EAT_BONUS;
            if (record.causedBeEaten) delta += EATEN_PENALTY;

            HashMap<String, Double> moveScores = learningData.computeIfAbsent(record.boardFeature, k -> new HashMap<>());
            double oldScore = moveScores.getOrDefault(record.move, 0.0);
            double newScore = oldScore + LEARNING_RATE * delta;
            moveScores.put(record.move, newScore);
        }

        saveLearningData();
        currentGameMoves.clear();
    }

    private static ArrayList<int[]> getAllLegalMoves(int[][] chessMap) {
        ArrayList<int[]> moves = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                int v = chessMap[i][j];
                if (v == 1 || v == 3) {
                    if (i - 1 >= 0 && chessMap[i - 1][j] == 5) {
                        moves.add(new int[]{i, j, i - 1, j});
                    }
                    if (i + 1 < 4 && chessMap[i + 1][j] == 5) {
                        moves.add(new int[]{i, j, i + 1, j});
                    }
                    if (j - 1 >= 0 && chessMap[i][j - 1] == 5) {
                        moves.add(new int[]{i, j, i, j - 1});
                    }
                    if (j + 1 < 4 && chessMap[i][j + 1] == 5) {
                        moves.add(new int[]{i, j, i, j + 1});
                    }
                }
            }
        }
        return moves;
    }

    private static int[] chooseBestLearnedMove(int[][] chessMap) {
        String feature = extractBoardFeature(chessMap);
        HashMap<String, Double> moveScores = learningData.get(feature);
        if (moveScores == null || moveScores.isEmpty()) {
            return null;
        }

        ArrayList<int[]> legalMoves = getAllLegalMoves(chessMap);
        double bestScore = -999999;
        int[] bestMove = null;

        for (int[] move : legalMoves) {
            String moveKey = encodeMove(move[0], move[1], move[2], move[3]);
            Double score = moveScores.get(moveKey);
            if (score != null && score > bestScore && score > 0) {
                bestScore = score;
                bestMove = move;
            }
        }
        return bestMove;
    }

    public static int[] computerRandom(int[][] chessMap, int x, int y) {
        boolean flagX = true;
        boolean flagY = true;
        boolean find = false;
        for (int zx = 0; zx < 4; zx++) {
            if (flagX) {
                zx = x - 1;
                flagX = false;
                continue;
            }
            for (int zy = 0; zy < 4; zy++) {
                if (flagY) {
                    zy = y - 1;
                    flagY = false;
                    continue;
                }
                if (chessMap[zx][zy] == 1) {
                    nowclick[0] = zx;
                    nowclick[1] = zy;
                    find = true;
                    break;
                }
            }
            if (find) break;
        }

        int xxx = nowclick[0];
        int yyy = nowclick[1];

        if (xxx - 1 >= 0) {
            if (chessMap[xxx - 1][yyy] == 5) {
                chessMap[xxx - 1][yyy] = 1;
                chessMap[nowclick[0]][nowclick[1]] = 5;
                nowclick[0] = xxx - 1;
                nowclick[1] = yyy;
                return nowclick;
            }
        }

        if (xxx + 1 <= 3) {
            if (chessMap[xxx + 1][yyy] == 5) {
                chessMap[xxx + 1][yyy] = 1;
                chessMap[nowclick[0]][nowclick[1]] = 5;
                nowclick[0] = xxx + 1;
                nowclick[1] = yyy;
                return nowclick;
            }
        }

        if (yyy - 1 >= 0) {
            if (chessMap[xxx][yyy - 1] == 5) {
                chessMap[xxx][yyy - 1] = 1;
                chessMap[nowclick[0]][nowclick[1]] = 5;
                nowclick[0] = xxx;
                nowclick[1] = yyy - 1;
                return nowclick;
            }
        }

        if (yyy + 1 <= 3) {
            if (chessMap[xxx][yyy + 1] == 5) {
                chessMap[xxx][yyy + 1] = 1;
                chessMap[nowclick[0]][nowclick[1]] = 5;
                nowclick[0] = xxx;
                nowclick[1] = yyy + 1;
                return nowclick;
            }
        }

        computerRandom(chessMap, nowclick[0], nowclick[1]++);
        return nowclick;
    }

    private static int[] selectedChess(int[][] chessMap) {
        Boolean flagX = true;
        Boolean flagY = true;
        int[] chessXY = {-1, -1};
        for (int x = 0; x < 4; x++) {
            if (flagX) {
                x = xx - 1;
                flagX = false;
                continue;
            }
            for (int y = 0; y < 4; y++) {
                if (flagY) {
                    y = yy - 1;
                    flagY = false;
                    continue;
                }
                if (chessMap[x][y] == 2) {
                    chessXY[0] = x;
                    chessXY[1] = y;
                    return chessXY;
                }
            }
        }
        return chessXY;
    }

    private static int[] rowColJudge(int[][] chessMap) {
        int[] chessXY = selectedChess(chessMap);
        int[] rowCol = new int[3];
        int result = 0;

        if (chessXY[0] == -1) {
            return rowCol;
        }

        result = 0;
        for (int y = 0; y < 4; y++) {
            result += chessMap[chessXY[0]][y];
        }
        if (result == 13) {
            rowCol[0] = chessXY[0];
            rowCol[1] = chessXY[1];
            rowCol[2] = 1;
            xx = chessXY[0];
            yy = chessXY[1] + 1;
            return rowCol;
        }

        result = 0;
        for (int x = 0; x < 4; x++) {
            result += chessMap[x][chessXY[1]];
        }
        if (result == 13) {
            rowCol[0] = chessXY[0];
            rowCol[1] = chessXY[1];
            rowCol[2] = 2;
            xx = chessXY[0];
            yy = chessXY[1] + 1;
            return rowCol;
        }

        xx = chessXY[0];
        yy = chessXY[1] + 1;
        rowCol = rowColJudge(chessMap);

        if (rowCol[2] == 0) {
            rowCol[2] = 3;
        }
        return rowCol;
    }

    private static int[] rowColEat(int[][] chessMap, int[] rowCol) {
        int[] nowClick = {-1, -1};

        if (rowCol[1] - 2 >= 0) {
            if (chessMap[rowCol[0]][rowCol[1] - 1] == 1) {
                if (rowCol[0] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] - 2] == 1) {
                        chessMap[rowCol[0]][rowCol[1] - 2] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] - 2] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] - 2;
                        return nowClick;
                    }
                }
                if (rowCol[0] + 1 < 4) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] - 2] == 1) {
                        chessMap[rowCol[0]][rowCol[1] - 2] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] - 2] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] - 2;
                        return nowClick;
                    }
                }
            }

            if (chessMap[rowCol[0]][rowCol[1] - 1] == 5 && chessMap[rowCol[0]][rowCol[1] - 2] == 1) {
                if (rowCol[0] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0]][rowCol[1] - 1] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] - 1;
                        return nowClick;
                    }
                }
                if (rowCol[0] + 1 < 4) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0]][rowCol[1] - 1] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] - 1;
                        return nowClick;
                    }
                }
            }
        }

        if (rowCol[1] + 2 < 4) {
            if (chessMap[rowCol[0]][rowCol[1] + 1] == 1) {
                if (rowCol[0] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] + 2] == 1) {
                        chessMap[rowCol[0]][rowCol[1] + 2] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] + 2] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] + 2;
                        return nowClick;
                    }
                }
                if (rowCol[0] + 1 < 4) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] + 2] == 1) {
                        chessMap[rowCol[0]][rowCol[1] + 2] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] + 2] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] + 2;
                        return nowClick;
                    }
                }
            }

            if (chessMap[rowCol[0]][rowCol[1] + 1] == 5 && chessMap[rowCol[0]][rowCol[1] + 2] == 1) {
                if (rowCol[0] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0]][rowCol[1] + 1] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] + 1;
                        return nowClick;
                    }
                }
                if (rowCol[0] + 1 < 4) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0]][rowCol[1] + 1] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0];
                        nowClick[1] = rowCol[1] + 1;
                        return nowClick;
                    }
                }
            }
        }

        if (rowCol[0] + 2 < 4) {
            if (chessMap[rowCol[0] + 1][rowCol[1]] == 1) {
                if (rowCol[1] - 1 >= 0) {
                    if (chessMap[rowCol[0] + 2][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0] + 2][rowCol[1]] = 1;
                        chessMap[rowCol[0] + 2][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0] + 2;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
                if (rowCol[1] + 1 < 4) {
                    if (chessMap[rowCol[0] + 2][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0] + 2][rowCol[1]] = 1;
                        chessMap[rowCol[0] + 2][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0] + 2;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
            }

            if (chessMap[rowCol[0] + 1][rowCol[1]] == 5 && chessMap[rowCol[0] + 2][rowCol[1]] == 1) {
                if (rowCol[1] - 1 >= 0) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0] + 1][rowCol[1]] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0] + 1;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
                if (rowCol[1] + 1 < 4) {
                    if (chessMap[rowCol[0] + 1][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0] + 1][rowCol[1]] = 1;
                        chessMap[rowCol[0] + 1][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0] + 1;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
            }
        }

        if (rowCol[0] - 2 >= 0) {
            if (chessMap[rowCol[0] - 1][rowCol[1]] == 1 && chessMap[rowCol[0] - 2][rowCol[1]] == 5) {
                if (rowCol[1] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 2][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0] - 2][rowCol[1]] = 1;
                        chessMap[rowCol[0] - 2][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0] - 2;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
                if (rowCol[1] + 1 < 4) {
                    if (chessMap[rowCol[0] - 2][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0] - 2][rowCol[1]] = 1;
                        chessMap[rowCol[0] - 2][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0] - 2;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
            }

            if (chessMap[rowCol[0] - 1][rowCol[1]] == 5 && chessMap[rowCol[0] - 2][rowCol[1]] == 1) {
                if (rowCol[1] - 1 >= 0) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] - 1] == 1) {
                        chessMap[rowCol[0] - 1][rowCol[1]] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] - 1] = 5;
                        nowClick[0] = rowCol[0] - 1;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
                if (rowCol[1] + 1 < 4) {
                    if (chessMap[rowCol[0] - 1][rowCol[1] + 1] == 1) {
                        chessMap[rowCol[0] - 1][rowCol[1]] = 1;
                        chessMap[rowCol[0] - 1][rowCol[1] + 1] = 5;
                        nowClick[0] = rowCol[0] - 1;
                        nowClick[1] = rowCol[1];
                        return nowClick;
                    }
                }
            }
        }
        return nowClick;
    }

    public static int[] computerPlayer(int[][] chessMap) {
        String boardFeature = extractBoardFeature(chessMap);
        int blackEatPrev = blackEatBefore;

        int[] learnedMove = chooseBestLearnedMove(chessMap);
        if (learnedMove != null) {
            int fromRow = learnedMove[0];
            int fromCol = learnedMove[1];
            int toRow = learnedMove[2];
            int toCol = learnedMove[3];

            chessMap[toRow][toCol] = 1;
            chessMap[fromRow][fromCol] = 5;

            String moveStr = encodeMove(fromRow, fromCol, toRow, toCol);
            recordMove(boardFeature, moveStr);

            nowclick[0] = toRow;
            nowclick[1] = toCol;
            return nowclick;
        }

        int[][] boardCopy = deepCopyBoard(chessMap);
        int fromRow = -1, fromCol = -1;
        int[] nowClick = {-1, -1};
        int[] rowCol = new int[3];
        rowCol = rowColJudge(boardCopy);

        switch (rowCol[2]) {
            case 1: {
                nowClick = rowColEat(boardCopy, rowCol);
                if (nowClick[0] != -1) {
                    break;
                }
            }
            case 2: {
                nowClick = rowColEat(boardCopy, rowCol);
                if (nowClick[0] != -1) {
                    break;
                }
            }
        }

        if (nowClick[0] != -1) {
            int toR = nowClick[0];
            int toC = nowClick[1];
            int[][] tempBoard = deepCopyBoard(chessMap);
            int fR = -1, fC = -1;
            if (toR - 1 >= 0 && tempBoard[toR - 1][toC] == 1) {
                fR = toR - 1;
                fC = toC;
            } else if (toR + 1 < 4 && tempBoard[toR + 1][toC] == 1) {
                fR = toR + 1;
                fC = toC;
            } else if (toC - 1 >= 0 && tempBoard[toR][toC - 1] == 1) {
                fR = toR;
                fC = toC - 1;
            } else if (toC + 1 < 4 && tempBoard[toR][toC + 1] == 1) {
                fR = toR;
                fC = toC + 1;
            }

            if (fR != -1) {
                chessMap[toR][toC] = 1;
                chessMap[fR][fC] = 5;
                String moveStr = encodeMove(fR, fC, toR, toC);
                recordMove(boardFeature, moveStr);
                nowclick[0] = toR;
                nowclick[1] = toC;
                return nowclick;
            }
        }

        if (rowCol[2] == 0) {
            int[][] tempBoard = deepCopyBoard(chessMap);
            int[] randResult = computerRandom(tempBoard, 0, 0);
            int toR = randResult[0];
            int toC = randResult[1];
            int fR = -1, fC = -1;
            if (toR - 1 >= 0 && chessMap[toR - 1][toC] == 1) {
                fR = toR - 1;
                fC = toC;
            } else if (toR + 1 < 4 && chessMap[toR + 1][toC] == 1) {
                fR = toR + 1;
                fC = toC;
            } else if (toC - 1 >= 0 && chessMap[toR][toC - 1] == 1) {
                fR = toR;
                fC = toC - 1;
            } else if (toC + 1 < 4 && chessMap[toR][toC + 1] == 1) {
                fR = toR;
                fC = toC + 1;
            }
            if (fR != -1) {
                chessMap[toR][toC] = 1;
                chessMap[fR][fC] = 5;
                String moveStr = encodeMove(fR, fC, toR, toC);
                recordMove(boardFeature, moveStr);
                nowclick[0] = toR;
                nowclick[1] = toC;
                return nowclick;
            }
        } else {
            return computerPlayer(chessMap);
        }

        return nowclick;
    }

    public static HashMap<String, HashMap<String, Double>> getLearningData() {
        return learningData;
    }

    public static int getLearnedPatternCount() {
        int count = 0;
        for (HashMap<String, Double> moves : learningData.values()) {
            count += moves.size();
        }
        return count;
    }
}
