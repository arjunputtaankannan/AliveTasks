package com.example.alivetasks.di

import com.example.alivetasks.data.notion.repository.NotionRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotionRepositoryEntryPoint {
    fun notionRepository(): NotionRepository
}
