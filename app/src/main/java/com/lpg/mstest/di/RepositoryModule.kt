package com.lpg.mstest.di

import com.lpg.mstest.data.repository.BenchmarkRepositoryImpl
import com.lpg.mstest.data.repository.StorageRepositoryImpl
import com.lpg.mstest.domain.repository.BenchmarkRepository
import com.lpg.mstest.domain.repository.StorageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBenchmarkRepository(
        benchmarkRepositoryImpl: BenchmarkRepositoryImpl
    ): BenchmarkRepository

    @Binds
    @Singleton
    abstract fun bindStorageRepository(
        storageRepositoryImpl: StorageRepositoryImpl
    ): StorageRepository
}