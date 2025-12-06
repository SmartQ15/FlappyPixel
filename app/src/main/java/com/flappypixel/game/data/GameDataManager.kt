package com.flappypixel.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "flappy_data")

class GameDataManager(private val context: Context) {
    
    companion object {
        private val HIGH_SCORE = intPreferencesKey("high_score")
        private val TOTAL_COINS = intPreferencesKey("total_coins")
        private val SELECTED_BIRD = intPreferencesKey("selected_bird")
        private val UNLOCKED_BIRDS = stringPreferencesKey("unlocked_birds")
        private val GAMES_PLAYED = intPreferencesKey("games_played")
        private val TOTAL_SCORE = intPreferencesKey("total_score")
        private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        private val ADS_REMOVED = booleanPreferencesKey("ads_removed")
    }
    
    // Flows
    val highScoreFlow: Flow<Int> = context.dataStore.data.map { it[HIGH_SCORE] ?: 0 }
    val coinsFlow: Flow<Int> = context.dataStore.data.map { it[TOTAL_COINS] ?: 0 }
    val selectedBirdFlow: Flow<Int> = context.dataStore.data.map { it[SELECTED_BIRD] ?: 0 }
    val soundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[SOUND_ENABLED] ?: true }
    val vibrationEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[VIBRATION_ENABLED] ?: true }
    val adsRemovedFlow: Flow<Boolean> = context.dataStore.data.map { it[ADS_REMOVED] ?: false }
    
    private var cachedHighScore = 0
    private var cachedCoins = 0
    private var cachedSelectedBird = 0
    private var cachedUnlockedBirds = mutableSetOf(0) // Bird 0 is always unlocked
    private var cachedGamesPlayed = 0
    private var cachedTotalScore = 0
    private var cachedSoundEnabled = true
    private var cachedVibrationEnabled = true
    private var cachedAdsRemoved = false
    
    suspend fun loadData() {
        val prefs = context.dataStore.data.first()
        cachedHighScore = prefs[HIGH_SCORE] ?: 0
        cachedCoins = prefs[TOTAL_COINS] ?: 0
        cachedSelectedBird = prefs[SELECTED_BIRD] ?: 0
        cachedGamesPlayed = prefs[GAMES_PLAYED] ?: 0
        cachedTotalScore = prefs[TOTAL_SCORE] ?: 0
        cachedSoundEnabled = prefs[SOUND_ENABLED] ?: true
        cachedVibrationEnabled = prefs[VIBRATION_ENABLED] ?: true
        cachedAdsRemoved = prefs[ADS_REMOVED] ?: false
        
        val unlockedStr = prefs[UNLOCKED_BIRDS] ?: "0"
        cachedUnlockedBirds = unlockedStr.split(",")
            .mapNotNull { it.toIntOrNull() }
            .toMutableSet()
        if (cachedUnlockedBirds.isEmpty()) cachedUnlockedBirds.add(0)
    }
    
    fun getHighScore(): Int = cachedHighScore
    fun getCoins(): Int = cachedCoins
    fun getSelectedBird(): Int = cachedSelectedBird
    fun getUnlockedBirds(): Set<Int> = cachedUnlockedBirds.toSet()
    fun getGamesPlayed(): Int = cachedGamesPlayed
    fun getTotalScore(): Int = cachedTotalScore
    fun isSoundEnabled(): Boolean = cachedSoundEnabled
    fun isVibrationEnabled(): Boolean = cachedVibrationEnabled
    fun isAdsRemoved(): Boolean = cachedAdsRemoved
    fun isBirdUnlocked(id: Int): Boolean = id in cachedUnlockedBirds
    
    suspend fun updateHighScore(score: Int) {
        if (score > cachedHighScore) {
            cachedHighScore = score
            context.dataStore.edit { it[HIGH_SCORE] = score }
        }
    }
    
    suspend fun addCoins(amount: Int) {
        cachedCoins += amount
        context.dataStore.edit { it[TOTAL_COINS] = cachedCoins }
    }
    
    suspend fun spendCoins(amount: Int): Boolean {
        if (cachedCoins >= amount) {
            cachedCoins -= amount
            context.dataStore.edit { it[TOTAL_COINS] = cachedCoins }
            return true
        }
        return false
    }
    
    suspend fun selectBird(id: Int) {
        if (id in cachedUnlockedBirds) {
            cachedSelectedBird = id
            context.dataStore.edit { it[SELECTED_BIRD] = id }
        }
    }
    
    suspend fun unlockBird(id: Int) {
        cachedUnlockedBirds.add(id)
        val str = cachedUnlockedBirds.joinToString(",")
        context.dataStore.edit { it[UNLOCKED_BIRDS] = str }
    }
    
    suspend fun recordGame(score: Int, coins: Int) {
        cachedGamesPlayed++
        cachedTotalScore += score
        cachedCoins += coins
        
        context.dataStore.edit { prefs ->
            prefs[GAMES_PLAYED] = cachedGamesPlayed
            prefs[TOTAL_SCORE] = cachedTotalScore
            prefs[TOTAL_COINS] = cachedCoins
        }
        
        updateHighScore(score)
    }
    
    suspend fun setSoundEnabled(enabled: Boolean) {
        cachedSoundEnabled = enabled
        context.dataStore.edit { it[SOUND_ENABLED] = enabled }
    }
    
    suspend fun setVibrationEnabled(enabled: Boolean) {
        cachedVibrationEnabled = enabled
        context.dataStore.edit { it[VIBRATION_ENABLED] = enabled }
    }
    
    suspend fun removeAds() {
        cachedAdsRemoved = true
        context.dataStore.edit { it[ADS_REMOVED] = true }
    }
}

// Bird data
data class BirdData(
    val id: Int,
    val name: String,
    val price: Int,
    val primaryColor: Int,
    val secondaryColor: Int,
    val beakColor: Int = 0xFFFF9800.toInt(),
    val eyeColor: Int = 0xFF000000.toInt()
)

object BirdShop {
    val birds = listOf(
        BirdData(0, "Classic", 0, 0xFFFFEB3B.toInt(), 0xFFFFC107.toInt()),
        BirdData(1, "Blue Jay", 100, 0xFF2196F3.toInt(), 0xFF1976D2.toInt()),
        BirdData(2, "Cardinal", 150, 0xFFF44336.toInt(), 0xFFD32F2F.toInt()),
        BirdData(3, "Parrot", 200, 0xFF4CAF50.toInt(), 0xFF388E3C.toInt()),
        BirdData(4, "Phoenix", 300, 0xFFFF5722.toInt(), 0xFFE64A19.toInt()),
        BirdData(5, "Neon", 400, 0xFF00FFFF.toInt(), 0xFFFF00FF.toInt()),
        BirdData(6, "Golden", 500, 0xFFFFD700.toInt(), 0xFFDAA520.toInt()),
        BirdData(7, "Shadow", 600, 0xFF424242.toInt(), 0xFF212121.toInt()),
        BirdData(8, "Ice", 700, 0xFFB3E5FC.toInt(), 0xFF81D4FA.toInt()),
        BirdData(9, "Lava", 800, 0xFFFF6F00.toInt(), 0xFFE65100.toInt()),
        BirdData(10, "Galaxy", 1000, 0xFF7C4DFF.toInt(), 0xFF651FFF.toInt()),
        BirdData(11, "Rainbow", 1500, 0xFFFF0000.toInt(), 0xFF00FF00.toInt()),
        BirdData(12, "Diamond", 2000, 0xFFE0F7FA.toInt(), 0xFFB2EBF2.toInt()),
        BirdData(13, "Ninja", 2500, 0xFF263238.toInt(), 0xFF37474F.toInt()),
        BirdData(14, "Robot", 3000, 0xFF78909C.toInt(), 0xFF546E7A.toInt()),
        BirdData(15, "King", 5000, 0xFFFFD700.toInt(), 0xFF9C27B0.toInt())
    )
    
    fun getBird(id: Int): BirdData = birds.find { it.id == id } ?: birds[0]
}
