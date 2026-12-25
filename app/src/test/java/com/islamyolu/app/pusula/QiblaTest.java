package com.islamyolu.app.pusula;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Kıble açısı, telefon yönü ve akıcı dönüş. */
public class QiblaTest {

    @Test
    public void bearingMatchesKnownCities() {
        assertEquals(151.6, QiblaMath.bearing(41.0082, 28.9784), 0.5);  // İstanbul
        assertEquals(119.0, QiblaMath.bearing(51.5074, -0.1278), 0.5);  // Londra
        assertEquals(58.5, QiblaMath.bearing(40.7128, -74.0060), 0.5);  // New York
        assertEquals(295.1, QiblaMath.bearing(-6.2088, 106.8456), 0.5); // Cakarta
        assertEquals(180, QiblaMath.bearing(40, 39.8262), 0.001);       // Kâbe'nin tam kuzeyi
    }

    @Test
    public void distanceIsReasonable() {
        assertEquals(0, QiblaMath.distanceKm(21.4225, 39.8262), 0.001);
        assertEquals(2405, QiblaMath.distanceKm(41.0082, 28.9784), 15);
    }

    @Test
    public void turnTakesShortWayAcrossNorth() {
        assertEquals(20, QiblaMath.shortestTurn(350, 10), 1e-9);
        assertEquals(-20, QiblaMath.shortestTurn(10, 350), 1e-9);
        assertEquals(180, QiblaMath.shortestTurn(0, 180), 1e-9);
    }

    /** Telefon yatık, üst kenarı doğuya bakıyor. */
    private static final float[] FLAT_EAST = {0, 1, 0, -1, 0, 0, 0, 0, 1};
    /** Telefon dik, arka yüzü doğuya bakıyor (X = güney, Y = yukarı, Z = batı). */
    private static final float[] UPRIGHT_EAST = {0, 0, -1, -1, 0, 0, 0, 1, 0};

    @Test
    public void headingWorksFlatAndUpright() {
        assertEquals(90, QiblaMath.heading(FLAT_EAST, 0), 1e-6);
        assertEquals(90, QiblaMath.heading(UPRIGHT_EAST, 0), 1e-6);
    }

    @Test
    public void headingFollowsScreenRotation() {
        // Aynı duruşta ekranın üstü cihazın sağ kenarıysa (ROTATION_90) yön güneydir
        assertEquals(180, QiblaMath.heading(FLAT_EAST, 1), 1e-6);
        assertEquals(270, QiblaMath.heading(FLAT_EAST, 2), 1e-6);
        assertEquals(0, QiblaMath.heading(FLAT_EAST, 3), 1e-6);
    }

    @Test
    public void smootherCrossesNorthWithoutSpinningOrOvershoot() {
        HeadingSmoother smoother = new HeadingSmoother();
        smoother.setTarget(350);
        assertEquals("İlk değer beklemeden gösterilir", 350, smoother.get(), 1e-9);
        smoother.setTarget(10);
        double previous = -10;
        boolean moving = true;
        for (int frame = 0; frame < 120 && moving; frame++) {
            moving = smoother.advance(1 / 60d);
            double value = QiblaMath.shortestTurn(0, smoother.get());
            assertTrue("Geri dönmez: " + value, value >= previous - 1e-9);
            assertTrue("Taşmaz: " + value, value <= 10 + 1e-9);
            previous = value;
        }
        assertFalse("İki saniyede durur", moving);
        assertEquals(10, smoother.get(), 1e-9);
    }

    @Test
    public void smootherIsFrameRateIndependent() {
        HeadingSmoother slow = new HeadingSmoother();
        HeadingSmoother fast = new HeadingSmoother();
        slow.setTarget(0);
        fast.setTarget(0);
        slow.setTarget(90);
        fast.setTarget(90);
        for (int i = 0; i < 12; i++) {
            slow.advance(1 / 60d);
            fast.advance(1 / 120d);
            fast.advance(1 / 120d);
        }
        assertEquals(slow.get(), fast.get(), 1e-6);
    }

    @Test
    public void guideDoesNotFlickerAtLimits() {
        QiblaGuide guide = new QiblaGuide();
        assertEquals(QiblaGuide.Turn.RIGHT, guide.update(5));
        assertEquals(QiblaGuide.Turn.ALIGNED, guide.update(2.5));
        assertEquals("6 dereceye kadar kıblede sayılır", QiblaGuide.Turn.ALIGNED, guide.update(-5));
        assertEquals(QiblaGuide.Turn.LEFT, guide.update(-7));
        assertEquals("Kıble arkadayken yön değişmez", QiblaGuide.Turn.LEFT, guide.update(178));
        assertEquals(QiblaGuide.Turn.RIGHT, guide.update(150));
    }
}
