package com.labirent.ai;

import com.labirent.model.Direction;
import com.labirent.model.Maze;
import com.labirent.model.Position;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

/**
 * BFS, A* ve DFS algoritmaları ile labirentte fareden peynire yol bulan AI motoru.
 * Farenin sokakları tek tek (sıçrama yapmadan) fiziksel olarak dolaşabileceği keşif yürüyüşü üretir.
 */
public final class Pathfinder {

    private Pathfinder() {
    }

    public static SearchResult findPath(Maze maze, Position start, Position goal, AlgorithmType algorithm) {
        return switch (algorithm) {
            case BFS -> bfs(maze, start, goal);
            case A_STAR -> aStar(maze, start, goal);
            case DFS -> dfs(maze, start, goal);
        };
    }

    public static SearchResult bfs(Maze maze, Position start, Position goal) {
        List<Position> visitedOrder = new ArrayList<>();
        Map<Position, Position> parent = new HashMap<>();
        if (!maze.isWalkable(start) || !maze.isWalkable(goal)) {
            return new SearchResult(AlgorithmType.BFS, false, List.of(), visitedOrder, visitedOrder, parent);
        }

        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            visitedOrder.add(current);

            if (current.equals(goal)) {
                List<Position> walk = buildCorridorWalk(start, goal, visitedOrder, parent, false);
                return new SearchResult(
                        AlgorithmType.BFS,
                        true,
                        reconstructPath(parent, start, goal),
                        visitedOrder,
                        walk,
                        parent
                );
            }

            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (maze.isWalkable(next) && visited.add(next)) {
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }

        return new SearchResult(AlgorithmType.BFS, false, List.of(), visitedOrder, visitedOrder, parent);
    }

    public static SearchResult aStar(Maze maze, Position start, Position goal) {
        List<Position> visitedOrder = new ArrayList<>();
        Map<Position, Position> parent = new HashMap<>();
        if (!maze.isWalkable(start) || !maze.isWalkable(goal)) {
            return new SearchResult(AlgorithmType.A_STAR, false, List.of(), visitedOrder, visitedOrder, parent);
        }

        record Node(Position pos, int gScore, int fScore) {}

        PriorityQueue<Node> openSet = new PriorityQueue<>(
                Comparator.comparingInt(Node::fScore).thenComparingInt(Node::gScore)
        );
        Map<Position, Integer> bestG = new HashMap<>();
        Set<Position> closed = new HashSet<>();

        bestG.put(start, 0);
        openSet.add(new Node(start, 0, start.manhattanDistance(goal)));

        while (!openSet.isEmpty()) {
            Node currentNode = openSet.poll();
            Position current = currentNode.pos();

            if (!closed.add(current)) {
                continue;
            }
            visitedOrder.add(current);

            if (current.equals(goal)) {
                List<Position> walk = buildCorridorWalk(start, goal, visitedOrder, parent, true);
                return new SearchResult(
                        AlgorithmType.A_STAR,
                        true,
                        reconstructPath(parent, start, goal),
                        visitedOrder,
                        walk,
                        parent
                );
            }

            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (!maze.isWalkable(next) || closed.contains(next)) {
                    continue;
                }
                int tentativeG = currentNode.gScore() + 1;
                if (tentativeG < bestG.getOrDefault(next, Integer.MAX_VALUE)) {
                    bestG.put(next, tentativeG);
                    parent.put(next, current);
                    int f = tentativeG + next.manhattanDistance(goal);
                    openSet.add(new Node(next, tentativeG, f));
                }
            }
        }

        return new SearchResult(AlgorithmType.A_STAR, false, List.of(), visitedOrder, visitedOrder, parent);
    }

    public static SearchResult dfs(Maze maze, Position start, Position goal) {
        List<Position> visitedOrder = new ArrayList<>();
        List<Position> explorationWalk = new ArrayList<>();
        Map<Position, Position> parent = new HashMap<>();
        if (!maze.isWalkable(start) || !maze.isWalkable(goal)) {
            return new SearchResult(AlgorithmType.DFS, false, List.of(), visitedOrder, explorationWalk, parent);
        }

        Set<Position> visited = new HashSet<>();
        boolean found = dfsRecursive(maze, start, goal, visited, visitedOrder, explorationWalk, parent);
        List<Position> path = found ? reconstructPath(parent, start, goal) : List.of();
        return new SearchResult(AlgorithmType.DFS, found, path, visitedOrder, explorationWalk, parent);
    }

    private static boolean dfsRecursive(
            Maze maze,
            Position current,
            Position goal,
            Set<Position> visited,
            List<Position> visitedOrder,
            List<Position> explorationWalk,
            Map<Position, Position> parent
    ) {
        visited.add(current);
        visitedOrder.add(current);
        explorationWalk.add(current);

        if (current.equals(goal)) {
            return true;
        }

        for (Direction dir : Direction.values()) {
            Position next = current.move(dir);
            if (maze.isWalkable(next) && !visited.contains(next)) {
                parent.put(next, current);
                if (dfsRecursive(maze, next, goal, visited, visitedOrder, explorationWalk, parent)) {
                    return true;
                }
                explorationWalk.add(current);
            }
        }
        return false;
    }

    /**
     * Arama ağacını sokak sokak (bir koridor bitmeden diğerine geçmeden,
     * çıkmaz sokaklardan adım adım geri dönerek) dolaşan yürüyüş listesi üretir.
     */
    private static List<Position> buildCorridorWalk(
            Position start,
            Position goal,
            List<Position> visitedOrder,
            Map<Position, Position> parentMap,
            boolean preferCloserToGoal
    ) {
        Map<Position, List<Position>> children = new HashMap<>();
        for (Position node : visitedOrder) {
            Position p = parentMap.get(node);
            if (p != null) {
                children.computeIfAbsent(p, k -> new ArrayList<>()).add(node);
            }
        }
        if (preferCloserToGoal) {
            Comparator<Position> byDist = Comparator.comparingInt(pos -> pos.manhattanDistance(goal));
            for (List<Position> list : children.values()) {
                list.sort(byDist);
            }
        }

        List<Position> walk = new ArrayList<>();
        traverseCorridors(start, goal, children, walk);
        return walk;
    }

    private static boolean traverseCorridors(
            Position current,
            Position goal,
            Map<Position, List<Position>> children,
            List<Position> walk
    ) {
        walk.add(current);
        if (current.equals(goal)) {
            return true;
        }
        List<Position> nextList = children.getOrDefault(current, List.of());
        for (Position child : nextList) {
            if (traverseCorridors(child, goal, children, walk)) {
                return true;
            }
            walk.add(current);
        }
        return false;
    }

    private static List<Position> reconstructPath(Map<Position, Position> parent, Position start, Position goal) {
        LinkedList<Position> path = new LinkedList<>();
        Position cur = goal;
        while (cur != null) {
            path.addFirst(cur);
            if (cur.equals(start)) {
                break;
            }
            cur = parent.get(cur);
        }
        return path.isEmpty() || !path.getFirst().equals(start) ? Collections.emptyList() : path;
    }
}
