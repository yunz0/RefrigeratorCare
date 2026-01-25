import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Url

interface FoodApiService {
    // 주소를 인자로 직접 받는 방식.
    @GET
    fun getProductByUrl(@Url url: String): Call<FoodApiResponse>
}