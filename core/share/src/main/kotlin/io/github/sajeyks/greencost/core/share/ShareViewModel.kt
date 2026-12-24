package io.github.sajeyks.greencost.core.share

import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.model.AppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShareViewModel @Inject constructor(
    private val userData: UserDataRepository,
    private val outlets: ShareOutlets,
    appInfo: AppInfo,
) : ViewModel() {
    val link: String = appInfo.shortLink
    private val fullLink: String = appInfo.downloadPage

    /** "Hide my amounts" is one remembered switch for every card. */
    val hideAmounts: StateFlow<Boolean> = userData.preferences.map { it.hideAmountsWhenSharing }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setHideAmounts(on: Boolean) = viewModelScope.launch { userData.setHideAmounts(on) }

    fun isInstalled(outlet: Outlet) = outlets.isInstalled(outlet)

    fun share(outlet: Outlet, card: ShareCard, image: Bitmap, hideCaption: Boolean, launch: (Intent) -> Unit) = viewModelScope.launch {
        val caption = card.caption(hideCaption, fullLink)
        _message.value = when (val r = outlets.share(outlet, image, "greencost-${card.id}", caption, launch)) {
            ShareResult.Opened -> null
            ShareResult.OpenedCaptionCopied -> "Caption with your link copied. Paste it in ${outlet.label}."
            ShareResult.Saved -> "Saved to Pictures › GreenCost."
            is ShareResult.Failed -> r.message
        }
    }

    fun messageShown() {
        _message.value = null
    }
}
