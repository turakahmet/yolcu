package com.islamyolu.app.account;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PointsMathTest {

    @Test
    public void initialGuestPoints_eskiAltinVarsaKorunur() {
        assertEquals(5400, PointsMath.initialGuestPoints(5400));
        assertEquals(0, PointsMath.initialGuestPoints(0));
    }

    @Test
    public void initialGuestPoints_eskiKayitYoksaVarsayilan() {
        assertEquals(PointsMath.DEFAULT_POINTS, PointsMath.initialGuestPoints(-1));
    }

    @Test
    public void apply_eklemeVeDusme() {
        assertEquals(1100, PointsMath.apply(1000, 100));
        assertEquals(950, PointsMath.apply(1000, -50));
    }

    @Test
    public void apply_sifirinAltinaInmez() {
        assertEquals(0, PointsMath.apply(30, -100));
    }

    @Test
    public void apply_tasmaOlmaz() {
        assertEquals(Integer.MAX_VALUE, PointsMath.apply(Integer.MAX_VALUE - 5, 100));
    }
}
