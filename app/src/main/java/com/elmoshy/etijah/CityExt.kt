package com.elmoshy.etijah

import com.batoulapps.adhan.CalculationMethod
import java.time.ZoneId

fun City.zoneId(): ZoneId = runCatching { ZoneId.of(tz) }.getOrElse { ZoneId.of("UTC") }

fun City.calcMethod(): CalculationMethod = when (method) {
    "EGYPTIAN" -> CalculationMethod.EGYPTIAN
    "UMM_AL_QURA" -> CalculationMethod.UMM_AL_QURA
    "DUBAI" -> CalculationMethod.DUBAI
    "KUWAIT" -> CalculationMethod.KUWAIT
    "QATAR" -> CalculationMethod.QATAR
    "SINGAPORE" -> CalculationMethod.SINGAPORE
    "KARACHI" -> CalculationMethod.KARACHI
    "TEHRAN" -> CalculationMethod.TEHRAN
    "TURKEY" -> CalculationMethod.TURKEY
    "NORTH_AMERICA" -> CalculationMethod.NORTH_AMERICA
    "MOON_SIGHTING_COMMITTEE" -> CalculationMethod.MOON_SIGHTING_COMMITTEE
    else -> CalculationMethod.MUSLIM_WORLD_LEAGUE
}
