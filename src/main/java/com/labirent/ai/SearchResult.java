package com.labirent.ai;

import com.labirent.model.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * Yol bulma algoritmasının ürettiği sonuç: bulunan rota, keşif sırası,
 * sokak sokak canlı keşif yürüyüşü ve ebeveyn haritası.
 */
public class SearchResult {
    private final AlgorithmType algorithm;
    private final boolean found;
    private final List<Position> path;
    private final List<Position> visitedOrder;
    private final List<Position> explorationWalk;
    private final Map<Position, Position> parentMap;

    public SearchResult(AlgorithmType algorithm, boolean found, List<Position> path, List<Position> visitedOrder) {
        this(algorithm, found, path, visitedOrder, visitedOrder, Map.of());
    }

    public SearchResult(
            AlgorithmType algorithm,
            boolean found,
            List<Position> path,
            List<Position> visitedOrder,
            List<Position> explorationWalk,
            Map<Position, Position> parentMap
    ) {
        this.algorithm = algorithm;
        this.found = found;
        this.path = Collections.unmodifiableList(new ArrayList<>(path));
        this.visitedOrder = Collections.unmodifiableList(new ArrayList<>(visitedOrder));
        this.explorationWalk = Collections.unmodifiableList(new ArrayList<>(explorationWalk));
        this.parentMap = Collections.unmodifiableMap(parentMap);
    }

    public AlgorithmType getAlgorithm() {
        return algorithm;
    }

    public boolean isFound() {
        return found;
    }

    public List<Position> getPath() {
        return path;
    }

    public List<Position> getVisitedOrder() {
        return visitedOrder;
    }

    /**
     * Arama esnasında farenin sokak sokak izleyeceği fiziksel yürüyüş sırası.
     */
    public List<Position> getExplorationWalk() {
        return explorationWalk;
    }

    public Position getParentOf(Position pos) {
        return parentMap.get(pos);
    }

    /**
     * Başlangıçtan verilen keşfedilmiş hücreye uzanan mevcut arama dalını döner.
     */
    public List<Position> getBranchTo(Position target) {
        if (target == null) {
            return List.of();
        }
        LinkedList<Position> branch = new LinkedList<>();
        Position cur = target;
        int guard = parentMap.size() + 2;
        while (cur != null && guard-- > 0) {
            branch.addFirst(cur);
            cur = parentMap.get(cur);
        }
        return branch;
    }

    /**
     * Başlangıç hücresinden peynire ulaşmak için gereken hamle sayısı (yol uzunluğu - 1).
     */
    public int getMoveCount() {
        return found && !path.isEmpty() ? path.size() - 1 : -1;
    }
}
