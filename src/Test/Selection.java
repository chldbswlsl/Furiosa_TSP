package Test;

import java.util.*;

public class Selection {
    // 토너먼트 선택: 무작위 K개 경로 중 fitness(적합도)가 가장 큰 개체를 부모로 선택
    public static Route selection(Population pop, int k, Random rng) {
        List<Route> group = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            group.add(pop.getRoutes().get(rng.nextInt(pop.getRoutes().size())));
        }

        Route best = group.get(0);
        for (int i = 1; i < group.size(); i++) {
            if (group.get(i).getFitness() > best.getFitness()) {
                best = group.get(i);
            }
        }
        return best;
    }

    // (옵션) 룰렛휠 선택: fitness에 비례한 확률로 부모 1개 선택
    public static Route roulette(Population pop, Random rng) {
        double total = 0;
        for (Route r : pop.getRoutes()) total += r.getFitness();
        double pick = rng.nextDouble() * total;
        double acc = 0;
        for (Route r : pop.getRoutes()) {
            acc += r.getFitness();
            if (acc >= pick) return r;
        }
        return pop.getRoutes().get(pop.getRoutes().size() - 1);
    }
}
