package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int endX = targetUnit.getxCoordinate();
        int endY = targetUnit.getyCoordinate();
        if (!inside(startX, startY) || !inside(endX, endY)) {
            return List.of();
        }

        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        for (Unit unit : existingUnitList) {
            if (unit.isAlive() && inside(unit.getxCoordinate(), unit.getyCoordinate())) {
                blocked[unit.getxCoordinate()][unit.getyCoordinate()] = true;
            }
        }
        blocked[endX][endY] = false;

        // Сначала пробуем дойти без обходов за минимально возможное число шагов.
        List<Edge> direct = directPath(startX, startY, endX, endY, blocked);
        if (!direct.isEmpty()) {
            return direct;
        }

        Queue<Edge> queue = new ArrayDeque<>();
        Edge[][] parent = new Edge[WIDTH][HEIGHT];
        queue.add(new Edge(startX, startY));
        blocked[startX][startY] = true;

        // Поиск в ширину. Уже добавленные в очередь клетки повторно не посещаем.
        while (!queue.isEmpty()) {
            Edge current = queue.remove();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int x = current.getX() + dx;
                    int y = current.getY() + dy;
                    if (!inside(x, y) || blocked[x][y]) {
                        continue;
                    }
                    blocked[x][y] = true;
                    parent[x][y] = current;
                    Edge next = new Edge(x, y);
                    if (x == endX && y == endY) {
                        return restorePath(next, parent);
                    }
                    queue.add(next);
                }
            }
        }
        return List.of();
    }

    private boolean inside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private List<Edge> directPath(int x, int y, int endX, int endY, boolean[][] blocked) {
        List<Edge> path = new ArrayList<>();
        path.add(new Edge(x, y));
        while (x != endX || y != endY) {
            x += Integer.compare(endX, x);
            y += Integer.compare(endY, y);
            if (blocked[x][y]) {
                return List.of();
            }
            path.add(new Edge(x, y));
        }
        return path;
    }

    private List<Edge> restorePath(Edge cell, Edge[][] parent) {
        List<Edge> path = new ArrayList<>();
        while (cell != null) {
            path.add(cell);
            cell = parent[cell.getX()][cell.getY()];
        }
        Collections.reverse(path);
        return path;
    }
}
