package com.lumilith.gimbal.di

import com.lumilith.domain.GimbalLink
import com.lumilith.gimbal.HidGimbalLink
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GimbalModule {

    @Binds
    @Singleton
    abstract fun bindGimbalLink(impl: HidGimbalLink): GimbalLink
}
