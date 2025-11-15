package com.ezla.vocabulary.data

import com.ezla.vocabulary.data.repository.CardRepository
import com.ezla.vocabulary.data.repository.DefaultCardRepository
import com.ezla.vocabulary.data.repository.DefaultHomeRepository
import com.ezla.vocabulary.data.repository.DefaultWordBankRepository
import com.ezla.vocabulary.data.repository.HomeRepository
import com.ezla.vocabulary.data.repository.WordBankRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindHomeRepository(impl: DefaultHomeRepository): HomeRepository

    @Binds
    @Singleton
    abstract fun bindCardRepository(impl: DefaultCardRepository): CardRepository

    @Binds
    @Singleton
    abstract fun bindWordBankRepository(impl: DefaultWordBankRepository): WordBankRepository

}
