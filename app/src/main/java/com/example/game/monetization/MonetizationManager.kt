package com.example.game.monetization

import com.example.game.model.StoreOffer
import kotlinx.coroutines.delay

/**
 * Clean, Play-Policy-compliant monetization abstraction prepared for Google AdMob
 * (Rewarded Revive, Rewarded 2x Coins, Optional Interstitial pacing between runs)
 * and Google Play Billing IAPs. Never triggers ads during active gameplay.
 */
interface MonetizationService {
    suspend fun showRewardedAd(placementId: String): Boolean
    fun shouldOfferPostRunInterstitial(completedRunsThisSession: Int, interstitialsEnabled: Boolean): Boolean
    suspend fun processStoreOffer(offer: StoreOffer): Boolean
}

class OfflineReadyMonetizationService : MonetizationService {

    companion object {
        const val PLACEMENT_REWARDED_REVIVE = "rewarded_revive_slot"
        const val PLACEMENT_REWARDED_DOUBLE_COINS = "rewarded_2x_coins_slot"
        const val PLACEMENT_REWARDED_SHOP_DROP = "rewarded_shop_coin_drop"
    }

    override suspend fun showRewardedAd(placementId: String): Boolean {
        // Simulates rewarded video callback cleanly when running offline / without live AdMob unit IDs
        delay(650L)
        return true
    }

    override fun shouldOfferPostRunInterstitial(completedRunsThisSession: Int, interstitialsEnabled: Boolean): Boolean {
        // Strictly optional and paced (never during gameplay, at most every 4 completed runs)
        return interstitialsEnabled && completedRunsThisSession > 0 && completedRunsThisSession % 4 == 0
    }

    override suspend fun processStoreOffer(offer: StoreOffer): Boolean {
        delay(400L)
        return true
    }
}
