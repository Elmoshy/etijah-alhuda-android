package com.elmoshy.etijah

import android.icu.util.IslamicCalendar
import com.batoulapps.adhan.CalculationMethod
import java.time.ZoneId

/**
 * الدولة بتحدد تلقائيًا:
 * - طريقة حساب المواقيت (أم القرى للسعودية، الهيئة المصرية لمصر، دبي للإمارات...)
 * - المنطقة الزمنية اللي الأوقات بتتعرض بيها
 * - التقويم الهجري (أم القرى / فلكي / مدني)
 */
data class Country(
    val id: String,
    val name: String,
    val code: String,
    val tz: String,
    val method: CalculationMethod,
    val methodName: String,
    val hijri: IslamicCalendar.CalculationType,
    val hijriName: String
) {
    val zone: ZoneId get() = ZoneId.of(tz)

    /** نسخة جديدة كل مرة لأن الاستدعاء بيعدّل فيها المذهب */
    val parameters get() = method.parameters
}

object Countries {
    private fun c(
        id: String, name: String, code: String, tz: String,
        method: CalculationMethod, methodName: String,
        hijri: IslamicCalendar.CalculationType, hijriName: String
    ) = Country(id, name, code, tz, method, methodName, hijri, hijriName)

    val egypt = c("eg", "مصر", "EG", "Africa/Cairo",
        CalculationMethod.EGYPTIAN, "الهيئة المصرية العامة للمساحة",
        IslamicCalendar.CalculationType.ISLAMIC, "هجري فلكي")
    val saudi = c("sa", "السعودية", "SA", "Asia/Riyadh",
        CalculationMethod.UMM_AL_QURA, "أم القرى",
        IslamicCalendar.CalculationType.ISLAMIC_UMALQURA, "أم القرى")

    val all = listOf(
        egypt,
        saudi,
        c("ae", "الإمارات", "AE", "Asia/Dubai",
            CalculationMethod.DUBAI, "دبي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("kw", "الكويت", "KW", "Asia/Kuwait",
            CalculationMethod.KUWAIT, "الكويت",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("qa", "قطر", "QA", "Asia/Qatar",
            CalculationMethod.QATAR, "قطر",
            IslamicCalendar.CalculationType.ISLAMIC, "هجري فلكي"),
        c("bh", "البحرين", "BH", "Asia/Bahrain",
            CalculationMethod.DUBAI, "دبي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("om", "عُمان", "OM", "Asia/Muscat",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("jo", "الأردن", "JO", "Asia/Amman",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("ps", "فلسطين", "PS", "Asia/Hebron",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("sy", "سوريا", "SY", "Asia/Damascus",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("lb", "لبنان", "LB", "Asia/Beirut",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("iq", "العراق", "IQ", "Asia/Baghdad",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("ye", "اليمن", "YE", "Asia/Aden",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("ly", "ليبيا", "LY", "Africa/Tripoli",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("tn", "تونس", "TN", "Africa/Tunis",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("dz", "الجزائر", "DZ", "Africa/Algiers",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("ma", "المغرب", "MA", "Africa/Casablanca",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("sd", "السودان", "SD", "Africa/Khartoum",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("mr", "موريتانيا", "MR", "Africa/Nouakchott",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("so", "الصومال", "SO", "Africa/Mogadishu",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("dj", "جيبوتي", "DJ", "Africa/Djibouti",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
        c("km", "جزر القمر", "KM", "Indian/Comoro",
            CalculationMethod.MUSLIM_WORLD_LEAGUE, "رابطة العالم الإسلامي",
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL, "هجري مدني"),
    )

    fun byId(id: String): Country = all.firstOrNull { it.id == id } ?: egypt
}
