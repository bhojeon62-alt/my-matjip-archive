package kr.biho.matjip.ui.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ymd: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

/** 격자·입력칸: "2026.12.20" */
fun LocalDate.toShortText(): String = format(ymd)

/** 상세: "2026.12.20 (일)" */
fun LocalDate.toLongText(): String = format(ymd) + " (" + dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN) + ")"
