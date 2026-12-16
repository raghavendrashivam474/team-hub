package com.teamhub.ports

/**
 * Port providing the current instant in epoch milliseconds.
 * Keeps the application layer testable and the clock source replaceable.
 */
interface TimeProvider {
    fun nowEpochMillis(): Long
}