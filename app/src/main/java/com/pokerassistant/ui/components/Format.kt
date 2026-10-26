package com.pokerassistant.ui.components

/** 1850 -> "1 850" with U+00A0 so a stack never wraps. */
fun formatStack(value: Long): String =
    value.toString().reversed().chunked(3).joinToString("\u00A0").reversed()
