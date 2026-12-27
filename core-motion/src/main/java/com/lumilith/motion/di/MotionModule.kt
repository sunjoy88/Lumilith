package com.lumilith.motion.di

import com.lumilith.domain.MotionCapture
import com.lumilith.motion.GcsvMotionCapture
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MotionModule {

    @Binds
    @Singleton
    abstract fun bindMotionCapture(impl: GcsvMotionCapture): MotionCapture
}
