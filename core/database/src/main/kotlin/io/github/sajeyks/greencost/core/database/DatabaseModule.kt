package io.github.sajeyks.greencost.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): GreenCostDatabase =
        Room.databaseBuilder(context, GreenCostDatabase::class.java, "greencost.db").build()

    @Provides
    fun transactionDao(db: GreenCostDatabase): TransactionDao = db.transactionDao()
}
