package com.thebugbusters.noriweatherapp.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 → v2: tabela `api_key` (chave do Gemini salva pela pessoa). Só cria a tabela nova:
 * favoritas, cache e histórico do chat continuam como estavam.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `api_key` (`ownerId` TEXT NOT NULL, `apiKey` TEXT NOT NULL, PRIMARY KEY(`ownerId`))",
        )
    }
}
