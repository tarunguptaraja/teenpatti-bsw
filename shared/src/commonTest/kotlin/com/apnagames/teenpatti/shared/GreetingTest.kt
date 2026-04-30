package com.apnagames.teenpatti.shared

import kotlin.test.Test
import kotlin.test.assertTrue

class GreetingTest {
    @Test
    fun greetingIncludesSharedModuleText() {
        val msg = Greeting().message()
        assertTrue(msg.contains("shared module"))
    }
}
