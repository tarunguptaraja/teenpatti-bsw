package com.apnagames.teenpatti.shared

expect class Platform() {
    val name: String
}

class Greeting {
    fun message(): String = "Hello from shared module on ${Platform().name}"
}
