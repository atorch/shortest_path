package atorch.shortestpaths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.Arrays;

/**
 * "Netherlands" and "Kingdom of the Netherlands" share the European Netherlands (NLD). Tapping one of them and then
 * another country must not leave part of the route uncoloured or unnamed.
 */
@RunWith(RobolectricTestRunner.class)
public class ReviewMapTest {

    @Test
    public void routeColourSurvivesTappingTheNetherlands() {
        ReviewMap screen = review("France", "Kingdom of the Netherlands", "Germany");
        CountryMapView mapView = screen.findViewById(R.id.country_map);
        WorldMap.Feature nld = feature("NLD");
        int routeColour = mapView.fillColorFor(nld);

        screen.select("Netherlands", true);  // A tap on the European Netherlands
        assertNotEquals("selected", routeColour, mapView.fillColorFor(nld));
        screen.select("Germany", true);

        assertEquals(routeColour, mapView.fillColorFor(nld));
    }

    @Test
    public void routeNameSurvivesTappingTheKingdom() {
        ReviewMap screen = review("Belgium", "Netherlands", "Germany");
        CountryMapView mapView = screen.findViewById(R.id.country_map);
        WorldMap.Feature nld = feature("NLD");
        int routeColour = mapView.fillColorFor(nld);
        assertTrue(mapView.isLabelledHighlight(nld));

        screen.select("Kingdom of the Netherlands", true);  // A tap on Sint Maarten
        screen.select("Belgium", true);

        assertEquals(routeColour, mapView.fillColorFor(nld));
        assertTrue(mapView.isLabelledHighlight(nld));
    }

    private static ReviewMap review(String from, String via, String to) {
        Intent intent = ReviewMap.routeIntent(RuntimeEnvironment.getApplication(), ReviewMap.MODE_REVIEW, from, to,
                Arrays.asList(via));
        return Robolectric.buildActivity(ReviewMap.class, intent).setup().get();
    }

    private static WorldMap.Feature feature(String code) {
        try {
            for (WorldMap.Feature f : WorldMap.get(RuntimeEnvironment.getApplication()).features) {
                if (f.code.equals(code)) {
                    return f;
                }
            }
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        throw new AssertionError("No map unit " + code);
    }
}
