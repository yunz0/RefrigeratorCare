package com.example.refrigeratorcare.util


import com.example.refrigeratorcare.R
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
        // 1. 날짜 차이(Long)만 계산하는 내부 함수 (코드 중복 방지)
        private fun getDiffDays(targetDate: String): Long? {
            return try {
                val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val target = dateFormat.parse(targetDate)?.time ?: return null
                (target - today) / (24 * 60 * 60 * 1000)
            } catch (e: Exception) {
                null
            }
        }

        // 2. 기존 D-Day 텍스트 반환 함수
        fun calculateDday(targetDate: String): String {
            val diff = getDiffDays(targetDate) ?: return "형식 오류"
            return when {
                diff == 0L -> "D-Day"
                diff > 0 -> "D-${diff}"
                else -> "기한 만료 (${Math.abs(diff)}일 경과)"
            }
        }

        // 3. [추가] 날짜에 따른 색상 리소스 반환 함수
        // context.getColor()를 사용해 호출하는 쪽에서 바로 적용 가능하게 함
        fun getDdayColor(context: android.content.Context, targetDate: String): Int {
            val diff = getDiffDays(targetDate) ?: return context.getColor(R.color.dday_safe)

            val colorRes = when {
                diff < 0 -> R.color.dday_expired  // 만료
                diff <= 7 -> R.color.dday_warning // 7일 이내
                else -> R.color.dday_safe         // 여유
            }

            return context.getColor(colorRes)
        }
}