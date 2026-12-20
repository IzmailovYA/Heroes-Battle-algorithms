package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    private static class Node {
        final int x;
        final int y;
        final int gCost;
        final int fCost;

        Node(int x, int y, int gCost, int fCost) {
            this.x = x;
            this.y = y;
            this.gCost = gCost;
            this.fCost = fCost;
        }
    }

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();

        Set<Integer> blocked = new HashSet<>();
        for (Unit unit : existingUnitList) {
            if (unit != null && unit.isAlive() && unit != attackUnit && unit != targetUnit) {
                blocked.add(unit.getxCoordinate() * HEIGHT + unit.getyCoordinate());
            }
        }

        int[][] gScore = new int[WIDTH][HEIGHT];
        for (int[] row : gScore) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }
        boolean[][] closed = new boolean[WIDTH][HEIGHT];
        Edge[][] parent = new Edge[WIDTH][HEIGHT];

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.fCost));
        gScore[startX][startY] = 0;
        openSet.add(new Node(startX, startY, 0, heuristic(startX, startY, targetX, targetY)));

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            int cx = current.x;
            int cy = current.y;

            if (cx == targetX && cy == targetY) {
                return buildPath(parent, startX, startY, targetX, targetY);
            }

            if (closed[cx][cy]) {
                continue;
            }
            closed[cx][cy] = true;

            for (int[] dir : DIRECTIONS) {
                int nx = cx + dir[0];
                int ny = cy + dir[1];

                if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT || closed[nx][ny]) {
                    continue;
                }
                if (blocked.contains(nx * HEIGHT + ny)) {
                    continue;
                }

                int tentativeG = current.gCost + 1;
                if (tentativeG < gScore[nx][ny]) {
                    gScore[nx][ny] = tentativeG;
                    parent[nx][ny] = new Edge(cx, cy);
                    int fCost = tentativeG + heuristic(nx, ny, targetX, targetY);
                    openSet.add(new Node(nx, ny, tentativeG, fCost));
                }
            }
        }

        return Collections.emptyList();
    }

    // Расстояние Чебышёва: точная нижняя оценка для сетки с 8 направлениями движения
    private int heuristic(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    private List<Edge> buildPath(Edge[][] parent, int startX, int startY, int targetX, int targetY) {
        List<Edge> path = new ArrayList<>();
        int currX = targetX;
        int currY = targetY;

        while (currX != startX || currY != startY) {
            path.add(new Edge(currX, currY));
            Edge p = parent[currX][currY];
            currX = p.getX();
            currY = p.getY();
        }
        path.add(new Edge(startX, startY));
        Collections.reverse(path);
        return path;
    }
}
