package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AppConfig
import com.example.data.model.PaisaConstants
import com.example.data.model.ThemeMode

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val openingCapitalPaise: Long = 0L,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val themeMode: String = ThemeMode.LIGHT.value,
    val defaultMonthlyBudgetPaise: Long = 0L,
    val hasCompletedOnboarding: Boolean = false,
    val apkUpdateUrl: String = PaisaConstants.DEFAULT_APK_RELEASES_URL
) {
    fun toDomain(): AppConfig = AppConfig(
        openingCapitalPaise = openingCapitalPaise,
        currencyCode = currencyCode,
        currencySymbol = currencySymbol,
        themeMode = ThemeMode.fromValue(themeMode),
        defaultMonthlyBudgetPaise = defaultMonthlyBudgetPaise,
        hasCompletedOnboarding = hasCompletedOnboarding,
        apkUpdateUrl = apkUpdateUrl
    )
}
