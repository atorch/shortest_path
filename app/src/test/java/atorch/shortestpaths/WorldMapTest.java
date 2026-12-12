package atorch.shortestpaths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.RectF;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.Arrays;

/**
 * Countries with far-flung islands (France's overseas departments, the Aleutians, Svalbard, ...) have huge full
 * bounds. The map must zoom to, and size up, the main polygon instead, or a route through France zooms out to
 * half the world. Also checks that world_map.bin was rebuilt after changes to scripts/build_world_map.py.
 */
@RunWith(RobolectricTestRunner.class)
public class WorldMapTest {

    private WorldMap map;

    @Before
    public void loadMap() throws Exception {
        map = WorldMap.get(RuntimeEnvironment.getApplication());
    }

    @Test
    public void franceZoomsToMainlandFrance() {
        WorldMap.Feature france = map.primaryFeatureFor("France");
        assertTrue("France's full bounds include the Caribbean", france.bounds.left < x(-60));
        assertInside(france.mainBounds, -6, 10, 41, 52);
    }

    @Test
    public void unitedStatesAndRussiaDoNotSpanTheWorld() {
        // Both cross 180° (the Aleutians, Chukotka), so their full bounds are the whole width of the map
        WorldMap.Feature usa = map.primaryFeatureFor("United States");
        WorldMap.Feature russia = map.primaryFeatureFor("Russia");
        assertTrue(usa.bounds.width() > 0.9f);
        assertTrue(russia.bounds.width() > 0.9f);
        assertInside(usa.mainBounds, -170, -60, 15, 72);  // Alaska is near enough to count
        assertTrue("Russia: " + russia.mainBounds, russia.mainBounds.left > x(20));
    }

    @Test
    public void indonesiaKeepsItsMainIslands() {
        // Islands near the biggest one count too, or the label check would think Indonesia is just Borneo
        RectF indonesia = map.primaryFeatureFor("Indonesia").mainBounds;
        assertTrue(indonesia.toString(), indonesia.contains(x(100), y(0)));  // Sumatra
        assertTrue(indonesia.toString(), indonesia.contains(x(110), y(-7)));  // Java
        assertTrue(indonesia.toString(), indonesia.contains(x(115), y(0)));  // Borneo
    }

    @Test
    public void routeThroughFranceFitsWesternEurope() {
        CountryMapView view = new CountryMapView(RuntimeEnvironment.getApplication());
        view.setMap(map);
        RectF fit = view.boundsOf(Arrays.asList("Spain", "France", "Germany"));
        assertNotNull(fit);
        assertInside(fit, -10, 16, 34, 56);  // So not the Canary Islands either
    }

    @Test
    public void netherlandsLooksSmallerThanGermany() {
        // Area decides draw order and which names win when labels collide. The Caribbean Netherlands
        // used to make the Netherlands look bigger than Germany (and Svalbard made Norway bigger than Sweden).
        assertTrue(map.primaryFeatureFor("Netherlands").area < map.primaryFeatureFor("Germany").area);
        assertFalse(map.primaryFeatureFor("Netherlands").mainBounds.contains(x(-68), y(12)));  // Bonaire
    }

    @Test
    public void separatelyDrawnAreasBelongToTheirCountries() {
        // Otherwise they're grey "not part of our travels" land: Somaliland even cut Somalia off from Djibouti
        assertEquals("Somalia", map.countryNameFor(feature("SOL")));
        assertEquals("Cyprus", map.countryNameFor(feature("CYN")));
        assertEquals("People's Republic of China", map.countryNameFor(feature("HKG")));
        // Kaliningrad has its own name, but Lithuania borders Russia in the puzzles, so it's part of Russia too
        assertTrue(map.featuresFor("Russia").contains(feature("KAL")));
    }

    private WorldMap.Feature feature(String code) {
        for (WorldMap.Feature f : map.features) {
            if (f.code.equals(code)) {
                return f;
            }
        }
        throw new AssertionError("No map unit " + code);
    }

    private static void assertInside(RectF rect, double west, double east, double south, double north) {
        String message = rect + " should be inside lon " + west + ".." + east + ", lat " + south + ".." + north;
        assertTrue(message, rect.left >= x(west) && rect.right <= x(east));
        assertTrue(message, rect.top >= y(north) && rect.bottom <= y(south));
    }

    /** Longitude to map x (see WorldMap: Web Mercator in the unit square). */
    private static float x(double lon) {
        return (float) ((lon + 180.0) / 360.0);
    }

    /** Latitude to map y (0 at the top). */
    private static float y(double lat) {
        return (float) ((1.0 - Math.log(Math.tan(Math.PI / 4.0 + Math.toRadians(lat) / 2.0)) / Math.PI) / 2.0);
    }
}
