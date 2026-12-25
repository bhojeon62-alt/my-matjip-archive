package kr.biho.matjip.data

/** 글자 칸 규칙(TRD.md 3장): 저장할 때 앞뒤 공백을 지우고, 공백만 있으면 빈칸(null)으로 저장한다. */
object TextRules {
    fun normalize(input: String?): String? {
        val trimmed = input?.trim() ?: return null
        return trimmed.ifEmpty { null }
    }
}
