import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import com.transit.trip.TripPlanner;

import java.util.List;
import java.util.Random;

/** Mesure jetable pour Q7 : ne pas commiter. */
public class PlanByBusBench {

    public static void main(String[] args) {
        CityMap map = TestMaps.defaultCity();
        List<Integer> stops = map.intersectionIds().stream().filter(map::isStop).toList();
        Random random = new Random(42);
        int[][] pairs = new int[10_000][2];
        for (int[] pair : pairs) {
            pair[0] = stops.get(random.nextInt(stops.size()));
            pair[1] = stops.get(random.nextInt(stops.size()));
        }

        TripPlanner warmUp = new TripPlanner(map, 5);
        for (int i = 0; i < 300; i++) {
            warmUp.planByBus(pairs[i][0], pairs[i][1]);
        }

        TripPlanner planner = new TripPlanner(map, 5);
        long start = System.nanoTime();
        long fingerprint = 0;
        for (int[] pair : pairs) {
            fingerprint = fingerprint * 31 + planner.planByBus(pair[0], pair[1]).toString().hashCode();
        }
        long millis = (System.nanoTime() - start) / 1_000_000;
        System.out.println(stops.size() + " arrêts | 10 000 appels : " + millis + " ms | empreinte : " + fingerprint);
    }
}