package com.focus.app.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

enum class PhoneBrand(val id: String, val faName: String, val enName: String) {
    XIAOMI("xiaomi", "شیائومی", "Xiaomi / POCO"),
    HONOR_HUAWEI("honor", "آنر / هواوی", "Honor / Huawei"),
    SAMSUNG("samsung", "سامسونگ", "Samsung"),
    GENERIC("generic", "سایر گوشی‌ها", "Other Android");

    companion object {
        fun fromId(id: String?): PhoneBrand =
            entries.firstOrNull { it.id == id } ?: detectCurrent()

        fun detectCurrent(): PhoneBrand {
            val combined = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
            return when {
                combined.contains("xiaomi") ||
                    combined.contains("redmi") ||
                    combined.contains("poco") -> XIAOMI

                combined.contains("honor") ||
                    combined.contains("huawei") -> HONOR_HUAWEI

                combined.contains("samsung") -> SAMSUNG

                else -> GENERIC
            }
        }
    }
}

data class GuideStep(
    val titleFa: String,
    val detailFa: String,
    val titleEn: String,
    val detailEn: String
)

object HideAppGuideHelper {

    fun getSteps(brand: PhoneBrand): List<GuideStep> = when (brand) {
        PhoneBrand.XIAOMI -> listOf(
            GuideStep(
                titleFa = "تنظیمات ← برنامه‌ها (Apps)",
                detailFa = "از صفحه تنظیمات گوشی، گزینه Apps (برنامه‌ها) رو پیدا کن و باز کن.",
                titleEn = "Settings > Apps",
                detailEn = "Scroll down in Settings and open Apps."
            ),
            GuideStep(
                titleFa = "قفل برنامه (App lock)",
                detailFa = "وارد بخش App lock بشو. در صورت درخواست رمز/اثرانگشت، تاییدش کن.",
                titleEn = "Open App lock",
                detailEn = "Select App lock and verify with your pattern or fingerprint."
            ),
            GuideStep(
                titleFa = "تب برنامه‌های مخفی (Hidden apps)",
                detailFa = "بالای صفحه روی Hidden apps بزن (در برخی مدل‌ها داخل برنامه Security هست).",
                titleEn = "Switch to Hidden apps",
                detailEn = "Tap Hidden apps at the top (or search 'Hidden apps' in Settings)."
            ),
            GuideStep(
                titleFa = "سوئیچ بازی/اپ موردنظر رو روشن کن",
                detailFa = "هر برنامه یا گیمی رو که بلاک کردی روشن کن تا از صفحه اصلی و منو غیب بشه!",
                titleEn = "Toggle blocked apps ON",
                detailEn = "Turn on the switch next to each blocked game/app to hide its icon."
            )
        )

        PhoneBrand.HONOR_HUAWEI -> listOf(
            GuideStep(
                titleFa = "تنظیمات ← حریم خصوصی (Privacy)",
                detailFa = "در تنظیمات گوشی، وارد بخش Privacy (حریم خصوصی) یا Security شو.",
                titleEn = "Settings > Privacy",
                detailEn = "Open Privacy (or Security) in your Honor/Huawei Settings."
            ),
            GuideStep(
                titleFa = "فضای خصوصی یا قفل برنامه (App Lock)",
                detailFa = "در MagicOS وارد «Hide apps» یا «App Lock» شو (می‌تونی در جستجوی تنظیمات بنویسی Hide).",
                titleEn = "Find Hide apps / App Lock",
                detailEn = "Use Settings search for 'Hide' or open App Lock / Parallel Space."
            ),
            GuideStep(
                titleFa = "یا در صفحه اصلی با دو انگشت باز کن",
                detailFa = "روی صفحه اصلی گوشی دو انگشتت رو از هم باز کن (Pinch Out) تا بخش Hidden Apps باز بشه.",
                titleEn = "Tip: Two-finger spread",
                detailEn = "On the home screen, spread two fingers outward to open Hidden Apps."
            ),
            GuideStep(
                titleFa = "برنامه‌های بلاک‌شده رو اضافه کن",
                detailFa = "آیکون + رو بزن و بازی یا اپ‌های مسدودشده رو انتخاب کن تا از منو مخفی بشن.",
                titleEn = "Select apps to hide",
                detailEn = "Tap + and pick the blocked games or apps to remove their icons from view."
            )
        )

        PhoneBrand.SAMSUNG -> listOf(
            GuideStep(
                titleFa = "تنظیمات ← صفحه اصلی (Home screen)",
                detailFa = "توی تنظیمات گوشی، بخش Home screen (صفحه اصلی) رو باز کن.",
                titleEn = "Settings > Home screen",
                detailEn = "Open Home screen settings in your Samsung Settings."
            ),
            GuideStep(
                titleFa = "مخفی کردن برنامه‌ها (Hide apps)",
                detailFa = "کمی پایین بیا و گزینه Hide apps on Home and Apps screens رو بزن.",
                titleEn = "Hide apps on Home & Apps",
                detailEn = "Tap 'Hide apps on Home and Apps screens'."
            ),
            GuideStep(
                titleFa = "بازی یا اپ موردنظر رو انتخاب کن",
                detailFa = "هر اپ یا گیمی رو که تو Focus بلاک کردی تیک بزن تا تو لیست مخفی‌ها بیاد.",
                titleEn = "Select your blocked apps",
                detailEn = "Check the apps or games you want out of sight."
            ),
            GuideStep(
                titleFa = "دکمه Done (انجام شد) رو بزن",
                detailFa = "برای ذخیره تغییرات دکمه Done پایین صفحه رو بزن تا آیکون‌ها غیب بشن.",
                titleEn = "Tap Done to save",
                detailEn = "Press Done at the bottom to immediately hide the selected icons."
            )
        )

        PhoneBrand.GENERIC -> listOf(
            GuideStep(
                titleFa = "جستجوی Hidden apps در تنظیمات",
                detailFa = "بالای تنظیمات گوشی کلمه «Hidden» یا «مخفی» یا «App lock» رو سرچ کن.",
                titleEn = "Search 'Hidden apps' in Settings",
                detailEn = "Use the search bar inside Settings to look for Hidden apps or App lock."
            ),
            GuideStep(
                titleFa = "یا تنظیمات لانچر (صفحه اصلی)",
                detailFa = "انگشتت رو روی فضای خالی صفحه اصلی نگه دار و Home settings ← Hide apps رو بزن.",
                titleEn = "Or open Launcher Settings",
                detailEn = "Long-press an empty space on your home screen > Home settings > Hide apps."
            ),
            GuideStep(
                titleFa = "انتخاب اپ‌های بلاک‌شده",
                detailFa = "بازی یا اپ‌هایی رو که نمی‌خوای دم دست باشن انتخاب کن و ذخیره رو بزن.",
                titleEn = "Select blocked apps",
                detailEn = "Pick every app you blocked in Focus and confirm to hide them."
            ),
            GuideStep(
                titleFa = "برگرد به Focus",
                detailFa = "آیکون مخفی می‌شه و Focus هم هر وقت بخوای طبق برنامه هفتگی محافظت می‌کنه.",
                titleEn = "Return to Focus",
                detailEn = "Icons stay hidden, and Focus enforces your weekly schedule automatically."
            )
        )
    }

    fun openBestSettingsScreen(context: Context, brand: PhoneBrand) {
        val candidates = mutableListOf<Intent>()
        when (brand) {
            PhoneBrand.XIAOMI -> {
                candidates.add(
                    Intent().setComponent(
                        ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.appmanager.ApplicationsDetailsActivity"
                        )
                    )
                )
                candidates.add(Intent(Settings.ACTION_APPLICATION_SETTINGS))
            }
            PhoneBrand.HONOR_HUAWEI -> {
                candidates.add(Intent(Settings.ACTION_PRIVACY_SETTINGS))
                candidates.add(Intent(Settings.ACTION_SECURITY_SETTINGS))
            }
            PhoneBrand.SAMSUNG -> {
                candidates.add(Intent(Settings.ACTION_HOME_SETTINGS))
            }
            PhoneBrand.GENERIC -> {
                candidates.add(Intent(Settings.ACTION_SETTINGS))
            }
        }
        candidates.add(Intent(Settings.ACTION_SETTINGS))

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return
        }
    }
}
