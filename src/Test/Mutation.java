package Test;

import java.util.*;

public class Mutation {
    // 스왑 변이: 확률적으로 두 위치의 도시를 교환(탐색 다양성 유지)
    public static void mutate(Route route, double mutationRate, Random rng) {
        List<City> cities = route.getCities();
        for (int i = 0; i < cities.size(); i++) {
            if (rng.nextDouble() < mutationRate) {
                int j = rng.nextInt(cities.size());
                City tmp = cities.get(i);
                cities.set(i, cities.get(j));
                cities.set(j, tmp);
            }
        }
        route.calculateDistance();
    }
}
