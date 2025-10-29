package Test;

import java.util.*;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        // 제공된 30개의 도시 좌표 (고정)
        List<City> cities = new ArrayList<>(Arrays.asList(
            new City(0, 12.4, 45.7),
            new City(1, 34.8, 67.1),
            new City(2, 89.5, 12.6),
            new City(3, 54.2, 88.4),
            new City(4, 22.1, 19.5),
            new City(5, 73.3, 52.9),
            new City(6, 16.8, 80.0),
            new City(7, 62.5, 25.4),
            new City(8, 45.1, 39.0),
            new City(9, 90.3, 75.6),
            new City(10, 11.7, 61.2),
            new City(11, 78.2, 32.5),
            new City(12, 24.3, 12.7),
            new City(13, 31.6, 54.1),
            new City(14, 50.5, 16.9),
            new City(15, 69.0, 69.3),
            new City(16, 80.4, 45.2),
            new City(17, 60.8, 10.1),
            new City(18, 14.5, 33.3),
            new City(19, 47.9, 78.0),
            new City(20, 28.0, 64.8),
            new City(21, 83.7, 20.9),
            new City(22, 18.2, 49.6),
            new City(23, 77.5, 59.4),
            new City(24, 35.2, 27.7),
            new City(25, 67.1, 81.5),
            new City(26, 41.0, 73.8),
            new City(27, 58.6, 36.4),
            new City(28, 25.9, 88.8),
            new City(29, 92.0, 41.3)
        ));

        final int populationSize = 100;
        final int eliteCount = 5;
        final int selectionSize = 5;
        final int generations = 500;

        final double heuristicRatio = 0.2;
        final double baseMutation = 0.05;
        final double decay = 0.995;
        final double floor = 0.005;
        final int patience = 150;

        // RNG 고정
        Random rng = new Random(42);
        Route.setRng(rng);

        // 초기 개체군 생성
        Population pop = new Population(populationSize, cities, rng, heuristicRatio);

        // 초기 상태 출력
        System.out.printf("초기 거리=%.6f | 초기 fitness=%.9f%n",
                pop.getBest().getDistance(), pop.getFittest().getFitness());

        Route bestEver = new Route(pop.getBest().getCities(), false);
        double bestDist = bestEver.getDistance();
        int noImprove = 0;

        double mutationRate = baseMutation;

        // GA 메인 루프
        for (int gen = 0; gen < generations; gen++) {
            mutationRate = Math.max(floor, baseMutation * Math.pow(decay, gen));

            Population next = new Population();

            // 1) 엘리트 보존
            List<Route> sorted = new ArrayList<>(pop.getRoutes());
            sorted.sort(Comparator.comparingDouble(Route::getDistance));
            for (int e = 0; e < eliteCount; e++) {
                next.addRoute(new Route(sorted.get(e).getCities(), false));
            }

            // 2) 선택→교차→변이
            for (int i = eliteCount; i < populationSize; i++) {
                Route p1 = Selection.selection(pop, selectionSize, rng);
                Route p2 = Selection.selection(pop, selectionSize, rng);
                Route child = Crossover.crossover(p1, p2, rng);
                Mutation.mutate(child, mutationRate, rng);
                next.addRoute(child);
            }

            pop = next;

            // 3) 베스트 갱신
            Route genBest = pop.getBest();
            Route genFit  = pop.getFittest();

            if (genBest.getDistance() + 1e-9 < bestDist) {
                bestEver = new Route(genBest.getCities(), false);
                bestDist = bestEver.getDistance();
                noImprove = 0;
            } else {
                noImprove++;
            }

            // 4) 로그 출력
            if (gen % 50 == 0 || gen == generations - 1) {
                System.out.printf("%3d세대 | dist=%.6f | fit=%.9f | mut=%.4f%n",
                        gen, genBest.getDistance(), genFit.getFitness(), mutationRate);
            }

            // 5) 조기 종료
            if (noImprove >= patience) {
                System.out.printf("조기 종료: %d세대 이후 개선 없음%n", gen);
                break;
            }

            // 6) Fitness 기록 저장
            saveFitnessByGeneration(gen, genBest.getDistance());
        }

        // 최종 결과 출력
        System.out.println("=== 최종 결과 ===");
        System.out.printf("최단 거리 : %.6f%n", bestEver.getDistance());
        System.out.printf("최대 fitness : %.9f%n", 1.0 / (bestEver.getDistance() + 1e-9));
        System.out.println("최적 경로 : " + bestEver.getTourWithHome());

        // === 최적 경로 CSV 저장 (0번 도시를 시작/끝으로 회전) ===
        List<City> tour = new ArrayList<>(bestEver.getCities());

        // 0번 도시 위치 찾기
        int startIdx = 0;
        for (int i = 0; i < tour.size(); i++) {
            if (tour.get(i).id == 0) {
                startIdx = i;
                break;
            }
        }

        // 0번부터 시작하도록 회전
        List<City> rotated = new ArrayList<>(tour.size());
        for (int i = 0; i < tour.size(); i++) {
            rotated.add(tour.get((startIdx + i) % tour.size()));
        }

        // CSV 저장 (헤더: Order,City ID / 마지막은 City(0) 귀환)
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("optimal_route.csv"))) {
            writer.write("Order,City ID\n");
            int order = 0;
            for (City city : rotated) {
                writer.write(order++ + ",City(" + city.id + ")\n");
            }
            writer.write(order + ",City(0)\n"); // 0으로 귀환
        } catch (IOException e) {
            e.printStackTrace();
        }

        // 도시 좌표 CSV 저장
        saveCitiesToCSV(cities);
    }

    // 도시 좌표 CSV 저장
    public static void saveCitiesToCSV(List<City> cities) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("cities.csv"))) {
            writer.write("id,x,y\n");
            for (City city : cities) {
                writer.write(city.id + "," + city.x + "," + city.y + "\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // 세대별 best distance CSV 저장(append)
    public static void saveFitnessByGeneration(int generation, double bestDistance) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("fitness_by_generation.csv", true))) {
            writer.write(generation + "," + bestDistance + "\n");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
