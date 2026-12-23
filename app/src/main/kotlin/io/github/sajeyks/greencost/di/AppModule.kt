package io.github.sajeyks.greencost.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.sajeyks.greencost.BuildConfig
import io.github.sajeyks.greencost.core.model.AppInfo
import io.github.sajeyks.greencost.core.model.SocialLink
import io.github.sajeyks.greencost.core.updater.UpdateConfig
import javax.inject.Singleton

/** Build facts the core modules need, in one place. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun appInfo(): AppInfo = AppInfo(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        downloadPage = BuildConfig.DOWNLOAD_PAGE,
        sourcePage = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}",
        selfUpdates = BuildConfig.SELF_UPDATE,
        socials = listOf(
            SocialLink("X", "@ahsam254", "https://x.com/ahsam254"),
            SocialLink("TikTok", "@ahsam_254", "https://www.tiktok.com/@ahsam_254"),
        ),
    )

    @Provides
    @Singleton
    fun updateConfig(): UpdateConfig = UpdateConfig(
        enabled = BuildConfig.SELF_UPDATE,
        owner = BuildConfig.GITHUB_OWNER,
        repo = BuildConfig.GITHUB_REPO,
        installedVersionCode = BuildConfig.VERSION_CODE,
        installedVersionName = BuildConfig.VERSION_NAME,
    )
}
