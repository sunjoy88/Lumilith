package com.lumilith.engine.di

import com.lumilith.engine.Camera2Engine
import com.lumilith.engine.InternalTimecodeSource
import com.lumilith.domain.CameraEngine
import com.lumilith.domain.TimecodeSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CameraModule {
    @Binds
    @Singleton
    abstract fun bindCameraEngine(impl: Camera2Engine): CameraEngine

    @Binds
    @Singleton
    abstract fun bindTimecodeSource(impl: InternalTimecodeSource): TimecodeSource
}
