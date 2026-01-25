import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface FoodApiService {
    @GET("api/{keyId}/{serviceId}/{dataType}/{startIdx}/{endIdx}")
    fun getProductByBarcode(
        @Path("keyId") key: String,       // 발급받은 인증키
        @Path("serviceId") service: String = "C005",
        @Path("dataType") type: String = "json",
        @Path("startIdx") start: Int = 1,
        @Path("endIdx") end: Int = 5,
        @Query("BAR_CD") barcode: String  // 이미지 3번의 추가 요청인자
    ): Call<FoodApiResponse>
}