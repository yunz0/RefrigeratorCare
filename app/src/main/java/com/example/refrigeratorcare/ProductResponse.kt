data class FoodApiResponse(
    val C005: C005Data // 서비스명(C005)이 최상위 키입니다.
)

data class C005Data(
    val row: List<ProductInfo>?,
    val total_count: String,
    val RESULT: ResultMessage
)

data class ProductInfo(
    val PRDLST_NM: String, // 제품명
    val BAR_CD: String     // 바코드번호
)

data class ResultMessage(
    val CODE: String,
    val MESSAGE: String
)