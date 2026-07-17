package com.example.myexpenses.core.di

import com.example.myexpenses.core.ml.MessageClassifier
import com.example.myexpenses.core.ml.TfliteMessageClassifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds the on-device classification engine. Swapping to a future
 * LlmMessageClassifier (Gemma / Gemini Nano) is a one-line change here —
 * nothing downstream of [MessageClassifier] is affected.
 *
 * [com.example.myexpenses.core.ml.SmsAnalyzer] and
 * [com.example.myexpenses.core.ml.SmsFieldExtractor] are constructor-injected
 * singletons, so they need no explicit provider.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class MlModule {

    @Binds
    @Singleton
    abstract fun bindMessageClassifier(impl: TfliteMessageClassifier): MessageClassifier
}
