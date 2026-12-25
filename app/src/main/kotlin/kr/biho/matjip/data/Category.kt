package kr.biho.matjip.data

/** 카테고리(TRD.md 3장). 저장·백업에는 이름(KOREAN…)을 쓰고 화면에는 label을 쓴다. 순서가 칩 순서다. */
enum class Category(val label: String) {
    KOREAN("한식"),
    CHINESE("중식"),
    JAPANESE("일식"),
    WESTERN("양식"),
    ASIAN("아시안"),
    CAFE_DESSERT("카페·디저트"),
    OTHER("기타");

    companion object {
        /** 저장된 이름을 되돌린다. 모르는 값이면 null(빈칸으로 취급). */
        fun fromStored(value: String?): Category? = entries.firstOrNull { it.name == value }
    }
}
