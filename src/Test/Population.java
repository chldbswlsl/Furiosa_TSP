package Test;

import java.util.*;

public class Population {
    private final List<Route> routes;

    // 초기 개체군 생성자: heuristicRatio 비율만큼 NN(최근접 이웃) 경로를 섞고 나머지는 랜덤
    public Population(int populationSize, List<City> allCities, Random rng, double heuristicRatio) {
        routes = new ArrayList<>();

        int heuristicCount = Math.max(0, Math.min(populationSize, (int) Math.round(populationSize * heuristicRatio)));

        for (int h = 0; h < heuristicCount; h++) {
            // nearestNeighborRoute 결과에 City(0)이 포함되지 않아도 Route가 자동으로 처리하도록 보강됨
            routes.add(nearestNeighborRoute(allCities, h % allCities.size()));
        }

        Route.setRng(rng);
        for (int i = heuristicCount; i < populationSize; i++) {
            // City(0) 포함된 전체 도시 리스트 그대로 전달
            routes.add(new Route(allCities, true));  // 항상 전체 도시 리스트 전달
        }
    }

    public Population() { routes = new ArrayList<>(); }

    public List<Route> getRoutes() { return routes; }

    public void addRoute(Route route) { routes.add(route); }

    public Route getBest() {
        Route best = routes.get(0);
        for (Route r : routes) {
            if (r.getDistance() < best.getDistance()) best = r;
        }
        return best;
    }

    public Route getFittest() {
        Route fittest = routes.get(0);
        for (Route r : routes) {
            if (r.getFitness() > fittest.getFitness()) fittest = r;
        }
        return fittest;
    }

    // 최근접 이웃(Nearest Neighbor) 경로 생성
    private static Route nearestNeighborRoute(List<City> all, int startIdx) {
        List<City> result = new ArrayList<>();
        boolean[] used = new boolean[all.size()];
        int cur = startIdx;
        result.add(all.get(cur));
        used[cur] = true;

        for (int k = 1; k < all.size(); k++) {
            int next = -1;
            double best = Double.POSITIVE_INFINITY;
            for (int j = 0; j < all.size(); j++) {
                if (!used[j]) {
                    double d = all.get(cur).getDistance(all.get(j));
                    if (d < best) {
                        best = d;
                        next = j;
                    }
                }
            }
            result.add(all.get(next));
            used[next] = true;
            cur = next;
        }

        // City(0)이 없을 경우 자동 추가 (home 보장)
        boolean hasHome = false;
        for (City c : result) {
            if (c.id == 0) {
                hasHome = true;
                break;
            }
        }
        if (!hasHome) {
            result.add(0, all.get(0)); // 항상 맨 앞에 City(0) 추가
        }

        return new Route(result, false);
    }
}
