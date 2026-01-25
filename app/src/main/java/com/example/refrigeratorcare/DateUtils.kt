package com.example.refrigeratorcare.util


import java.text.SimpleDateFormat
import java.util.*

/**
 * 유통기한 관련 날짜 계산을 도와주는 공통 도구 (Kotlin Object)
 *
 * DateUtils.calculateDday("2026.01.27") 처럼 불러서 사용
 */
object DateUtils {

    /**
     * "yyyy.MM.dd" 형식의 날짜를 받아 오늘 기준 D-Day를 반환.
     */
    fun calculateDday(targetDate: String): String {
        return try {
            // 1. 날짜 형식 정의 (예: 2026.01.25)
            val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)

            // 2. 오늘 날짜 구하기 (시, 분, 초는 0으로 초기화해서 날짜만 비교)
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            // 3. 목표 날짜(유통기한)를 숫자로 변환
            val targetDateParsed = dateFormat.parse(targetDate)
            val target = targetDateParsed?.time ?: return "날짜 오류"

            // 4. 차이 계산 (밀리초 단위 -> 일 단위로 변환)
            val diff = (target - today) / (24 * 60 * 60 * 1000)

            // 5. 결과 반환
            when {
                diff == 0L -> "D-Day"
                diff > 0 -> "D-${diff}"
                else -> "기한 만료 (${Math.abs(diff)}일 경과)"
            }
        } catch (e: Exception) {
            "형식 오류" // 날짜 포맷이 맞지 않을 경우
        }
    }

}