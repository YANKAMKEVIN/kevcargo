package dev.kevin.kevcargo.di

import java.time.LocalDate

actual fun currentEpochDay(): Long = LocalDate.now().toEpochDay()
