package com.itera.app.data.local

import androidx.room.withTransaction
import javax.inject.Inject
import javax.inject.Singleton

/** Lets repositories run several writes atomically without depending on Room directly. */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

@Singleton
class RoomTransactionRunner @Inject constructor(
    private val database: IteraDatabase,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction { block() }
}