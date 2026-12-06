package com.hightemp.proxy_switcher_vpn.di

import android.content.Context
import androidx.room.Room
import com.hightemp.proxy_switcher_vpn.data.local.AppDatabase
import com.hightemp.proxy_switcher_vpn.data.local.ProxyCheckDao
import com.hightemp.proxy_switcher_vpn.data.local.ProxyDao
import com.hightemp.proxy_switcher_vpn.data.local.RoutingDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "proxy_switcher_vpn.db"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5
            )
            .build()
    }

    @Provides
    fun provideProxyDao(database: AppDatabase): ProxyDao {
        return database.proxyDao()
    }

    @Provides
    fun provideRoutingDao(database: AppDatabase): RoutingDao {
        return database.routingDao()
    }

    @Provides
    fun provideProxyCheckDao(database: AppDatabase): ProxyCheckDao {
        return database.proxyCheckDao()
    }
}
