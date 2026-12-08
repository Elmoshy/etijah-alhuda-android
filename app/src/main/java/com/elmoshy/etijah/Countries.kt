package com.elmoshy.etijah

import android.icu.util.IslamicCalendar
import com.batoulapps.adhan.CalculationMethod
import java.time.ZoneId

/**
 * الدولة بتحدد تلقائيًا:
 * - طريقة حساب المواقيت (أم القرى للسعودية، الهيئة المصرية لمصر)
 * - المنطقة الزمنية اللي الأوقات بتتعرض بيها
 * - التقويم الهجري (أم القرى / فلكي)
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
    val egypt = Country(
        id = "eg", name = "مصر", code = "EG", tz = "Africa/Cairo",
        method = CalculationMethod.EGYPTIAN, methodName = "الهيئة المصرية العامة للمساحة",
        hijri = IslamicCalendar.CalculationType.ISLAMIC, hijriName = "هجري فلكي"
    )
    val saudi = Country(
        id = "sa", name = "السعودية", code = "SA", tz = "Asia/Riyadh",
        method = CalculationMethod.UMM_AL_QURA, methodName = "أم القرى",
        hijri = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA, hijriName = "أم القرى"
    )

    val all = listOf(egypt, saudi)

    fun byId(id: String): Country = all.firstOrNull { it.id == id } ?: egypt
}
