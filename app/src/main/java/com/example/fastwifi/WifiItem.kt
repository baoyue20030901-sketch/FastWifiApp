package com.example.fastwifi

data class WifiItem(
    val ssid: String,
    val capabilities: String,
    val level: Int,
    val isOpen: Boolean
)
