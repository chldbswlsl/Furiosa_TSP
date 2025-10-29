package Test;

import java.util.*;

public class Crossover {
    public static Route crossover(Route parent1, Route parent2, Random rng) {
        List<City> p1 = parent1.getCities();
        List<City> p2 = parent2.getCities();
        int size = p1.size();

        List<City> child = new ArrayList<>(Collections.nCopies(size, (City) null));

        int a = rng.nextInt(size);
        int b = rng.nextInt(size);
        int start = Math.min(a, b);
        int end   = Math.max(a, b);

        for (int i = start; i <= end; i++) {
            child.set(i, p1.get(i));
        }

        Set<City> inChild = new HashSet<>(child);
        int idx = (end + 1) % size;

        for (City c : p2) {
            if (c == null || inChild.contains(c)) continue;
            while (child.get(idx) != null)
                idx = (idx + 1) % size;
            child.set(idx, c);
            inChild.add(c);
            idx = (idx + 1) % size;
        }

        return new Route(child, false);
    }
}
