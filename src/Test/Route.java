package Test;

import java.util.*;

public class Route {
    private static Random RNG = new Random();
    public static void setRng(Random rng) { if (rng != null) RNG = rng; }

    private final List<City> inner;
    private City home;
    private double distance;
    private double fitness;

    public Route(List<City> cities) { this(cities, true); }

    public Route(List<City> cities, boolean shuffle) {
        // 1️⃣ id==0인 도시 탐색 (없으면 자동 추가)
        City foundHome = null;
        for (City c : cities) {
            if (c.id == 0) { foundHome = c; break; }
        }

        if (foundHome == null) {
            // ✅ City(0)이 없으면 자동으로 만들어 추가 (메시지 제거)
            foundHome = new City(0, 0, 0); // 좌표는 임시(실제 좌표는 Main에서 지정됨)
        }
        this.home = foundHome;

        // 2️⃣ 내부 경로(inner) = home 제외한 도시들
        this.inner = new ArrayList<>();
        for (City c : cities) {
            if (c.id != 0) this.inner.add(c);
        }

        // 3️⃣ 필요 시 셔플
        if (shuffle) {
            for (int i = inner.size() - 1; i > 0; i--) {
                int j = RNG.nextInt(i + 1);
                City t = this.inner.get(i);
                this.inner.set(i, this.inner.get(j));
                this.inner.set(j, t);
            }
        }

        calculateDistance();
    }

    public List<City> getCities() { return inner; }

    public List<City> getTourWithHome() {
        List<City> tour = new ArrayList<>(inner.size() + 2);
        tour.add(home);
        tour.addAll(inner);
        tour.add(home);
        return tour;
    }

    public double getDistance() { return distance; }
    public double getFitness()  { return fitness; }

    public void calculateDistance() {
        double total = 0.0;
        City prev = home;
        for (City c : inner) {
            total += prev.getDistance(c);
            prev = c;
        }
        total += prev.getDistance(home); // 마지막 → home 복귀
        this.distance = total;
        this.fitness = 1.0 / (this.distance + 1e-9);
    }
}
