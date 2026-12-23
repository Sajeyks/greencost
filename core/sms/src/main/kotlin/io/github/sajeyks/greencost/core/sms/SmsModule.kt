package io.github.sajeyks.greencost.core.sms

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SmsModule {
    @Binds
    abstract fun smsInbox(impl: AndroidSmsInbox): SmsInbox
}
