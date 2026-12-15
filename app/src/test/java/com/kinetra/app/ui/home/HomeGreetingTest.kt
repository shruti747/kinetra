package com.kinetra.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {

    @Test
    fun `resolveAthleteGreetingName extracts first name and falls back safely`() {
        assertEquals("Shruti", HomeViewModel.resolveAthleteGreetingName("Shruti Sharma"))
        assertEquals("Nanu", HomeViewModel.resolveAthleteGreetingName("  Nanu  "))
        assertEquals("Rahul", HomeViewModel.resolveAthleteGreetingName("Rahul"))
        assertEquals("Athlete", HomeViewModel.resolveAthleteGreetingName(""))
        assertEquals("Athlete", HomeViewModel.resolveAthleteGreetingName(null))
        assertEquals("Athlete", HomeViewModel.resolveAthleteGreetingName("shruti@example.com"))
    }
}
