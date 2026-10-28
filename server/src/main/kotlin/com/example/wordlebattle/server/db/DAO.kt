package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.Database

// Parent class of every server DAO: holds the database connection opened by DatabaseFactory.init()
abstract class DAO {
    protected val con: Database
        get() = DatabaseFactory.database
}
