package com.kinetra.app.community.model

import org.junit.Assert.*
import org.junit.Test

class IndianLocationCatalogTest {

    @Test
    fun `catalog contains all 36 indian states and union territories`() {
        assertEquals(36, IndianLocationCatalog.allStates.size)
        assertTrue(IndianLocationCatalog.isValidState("Tamil Nadu"))
        assertTrue(IndianLocationCatalog.isValidState("Delhi"))
        assertTrue(IndianLocationCatalog.isValidState("Puducherry"))
        assertFalse(IndianLocationCatalog.isValidState(""))
        assertFalse(IndianLocationCatalog.isValidState("InvalidState"))
    }

    @Test
    fun `citiesForState returns only cities belonging to selected state`() {
        val tnCities = IndianLocationCatalog.citiesForState("Tamil Nadu")
        assertTrue(tnCities.contains("Chennai"))
        assertTrue(tnCities.contains("Coimbatore"))
        assertTrue(tnCities.contains("Madurai"))
        assertTrue(tnCities.contains("Tiruchirappalli"))
        assertFalse(tnCities.contains("Mumbai"))
        assertFalse(tnCities.contains("Bengaluru"))
    }

    @Test
    fun `isValidCityForState rejects missing state or cross-state city`() {
        assertTrue(IndianLocationCatalog.isValidCityForState("Tamil Nadu", "Chennai"))
        assertFalse(IndianLocationCatalog.isValidCityForState("", "Chennai"))
        assertFalse(IndianLocationCatalog.isValidCityForState("Tamil Nadu", ""))
        assertFalse(IndianLocationCatalog.isValidCityForState("Tamil Nadu", "Mumbai"))
        assertFalse(IndianLocationCatalog.isValidCityForState("Maharashtra", "Chennai"))
    }

    @Test
    fun `searchStates and searchCities filter case-insensitively and formatLocation outputs City, State`() {
        val matchedStates = IndianLocationCatalog.searchStates("tamil")
        assertEquals(listOf("Tamil Nadu"), matchedStates)

        val matchedCities = IndianLocationCatalog.searchCities("Tamil Nadu", "coim")
        assertEquals(listOf("Coimbatore"), matchedCities)

        assertEquals("Chennai, Tamil Nadu", IndianLocationCatalog.formatLocation("Chennai", "Tamil Nadu"))
    }
}
