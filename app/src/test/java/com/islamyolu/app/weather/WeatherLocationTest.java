package com.islamyolu.app.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeatherLocationTest {

    @Test
    public void cacheKey_roundsToTwoDecimals() {
        assertEquals("41.01,28.95", new WeatherLocation(41.0122, 28.9497, 9541).cacheKey());
    }

    @Test
    public void isValid_rejectsEmptyAndOutOfRange() {
        assertTrue(WeatherLocation.isValid(39.92, 32.85));
        assertFalse(WeatherLocation.isValid(0, 0));
        assertFalse(WeatherLocation.isValid(Double.NaN, 32.85));
        assertFalse(WeatherLocation.isValid(91, 10));
        assertFalse(WeatherLocation.isValid(10, 181));
    }

    @Test
    public void sameCountry_acceptsLongOfficialName() {
        assertTrue(WeatherLocationResolver.sameCountry("TURKIYE", "TURKIYECUMHURIYETI"));
        assertTrue(WeatherLocationResolver.sameCountry("ALMANYA", "ALMANYA"));
        assertTrue(WeatherLocationResolver.sameCountry("", "RUSYA"));
        assertFalse(WeatherLocationResolver.sameCountry("TURKIYE", "RUSYA"));
        assertFalse(WeatherLocationResolver.sameCountry("TURKIYE", ""));
    }

    @Test
    public void titleCase_turkishAndForeignNames() {
        assertEquals("İstanbul", WeatherLocationResolver.titleCase("İSTANBUL"));
        assertEquals("Iğdır", WeatherLocationResolver.titleCase("IĞDIR"));
        assertEquals("Afyon-Karahisar", WeatherLocationResolver.titleCase("AFYON-KARAHİSAR"));
        assertEquals("München", WeatherLocationResolver.titleCase("MÜNCHEN"));
    }
}
