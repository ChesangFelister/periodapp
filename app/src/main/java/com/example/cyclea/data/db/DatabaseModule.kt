package com.example.cyclea.data.db

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext ctx: Context, keys: KeyManager): AppDatabase {
        System.loadLibrary("sqlcipher")
        val factory = SupportOpenHelperFactory(keys.databasePassphrase())
        return Room.databaseBuilder(ctx, AppDatabase::class.java, "cyclea.db")
            .openHelperFactory(factory)
            .build()
    }

    @Provides
    fun logDao(db: AppDatabase): LogDao = db.logDao()
}
