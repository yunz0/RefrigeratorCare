package com.example.refrigeratorcare

import FoodApiResponse
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.example.refrigeratorcare.util.DateUtils
import com.example.refrigeratorcare.data.ProductDBHelper
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory


/**
 * 상품 등록 화면: 바코드 스캔으로 상품 정보를, OCR로 유통기한을 자동 입력함
 */
class ActivityAdd : AppCompatActivity() {

    // UI 요소 선언.
    private lateinit var viewFinder: PreviewView
    private lateinit var edt_name: EditText
    private lateinit var edt_num: EditText
    private lateinit var edt_expiry_date: EditText
    private lateinit var btn_back: Button
    private lateinit var btn_save: Button
    private lateinit var dbHelper: ProductDBHelper


    // 카메라 분석을 비동기로 처리하기 위한 스레드 풀
    private lateinit var cameraExecutor: ExecutorService

    private var isApiLoading = false // [추가] API 호출 중인지 확인하는 플래그

    // ML Kit 인식기 초기화
    // 1. 한글 인식이 가능한 텍스트 인식기 (유통기한용)
    private val textRecognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    // 2. 바코드 스캐너
    private val barcodeScanner = BarcodeScanning.getClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add)

        // XML의 뷰들과 코드 연결
        viewFinder = findViewById(R.id.viewFinder)
        edt_name = findViewById(R.id.edt_name)
        edt_num = findViewById(R.id.edt_num) // 수량 EditText
        edt_expiry_date = findViewById(R.id.edt_expiry_date)
        btn_back = findViewById(R.id.btn_back)
        btn_save = findViewById(R.id.btn_save)
        dbHelper = ProductDBHelper(this)


        // 1. 카메라 권한 확인 및 실행 로직 (기존 유지)
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10)
        }

        // 2. [취소 버튼] 클릭 시 메인 화면으로 돌아감
        btn_back.setOnClickListener {
            // 현재 화면을 닫으면 스택 구조상 이전 화면(MainActivity)으로 돌아감.
            finish()
        }

        // 3. [저장 버튼] 클릭 시
        btn_save.setOnClickListener {
            val name = edt_name.text.toString().trim()
            val num = edt_num.text.toString().trim()
            val date = edt_expiry_date.text.toString().trim()

            // 1. 공백 체크
            if (name.isEmpty() || num.isEmpty() || date.isEmpty()) {
                Toast.makeText(this, "모든 정보를 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. 유통기한 형식 체크 (YYYY.MM.DD)
            // 숫지4개 . 숫자2개 . 숫자2개 인지 확인하는 정규식
            val datePattern = Regex("""^\d{4}\.\d{2}\.\d{2}$""")

            if (!date.matches(datePattern)) {
                Toast.makeText(this, "유통기한 형식이 올바르지 않습니다.\n(예: 2026.01.25)", Toast.LENGTH_SHORT).show()
                edt_expiry_date.requestFocus() // 입력창으로 포커스 이동
                return@setOnClickListener
            }

            // 3. 모든 통과 후 저장 로직
            val quantity = num.toIntOrNull() ?: 0 // 숫자가 아닐 경우 대비 안전하게 변환

            val product = Product(
                name = name,
                expiryDate = date,
                quantity = quantity
            )

            dbHelper.insertProduct(product)

            Toast.makeText(this, "등록 성공: $name", Toast.LENGTH_SHORT).show()
            finish()
        }


        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    /**
     * CameraX 초기화 및 Preview/Analysis 유즈케이스 바인딩
     */
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            // 앱의 생명주기에 카메라를 결합
            val cameraProvider = cameraProviderFuture.get()

            // 1. 미리보기(Preview) 설정: 실시간 화면 출력
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            // 2. 이미지 분석(Analysis) 설정: 실시간 프레임 분석
            val imageAnalyzer = ImageAnalysis.Builder()
                // 분석 속도가 느려지면 최신 프레임만 유지하고 나머지는 버림 (메모리 관리)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            try {
                // 기존 바인딩 해제 후 재바인딩
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Log.e("CameraX", "카메라 연결 실패", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        // 카메라 프레임의 실제 해상도
        val width = imageProxy.width
        val height = imageProxy.height

        // [ROI 설정] 프레임 내에서도 '중앙 박스' 안의 글자만 읽음
        // 가로 15%~85% (중앙 70%), 세로 30%~70% (중앙 40%) 영역
        val roiRect = android.graphics.Rect(
            (width * 0.15).toInt(),
            (height * 0.30).toInt(),
            (width * 0.85).toInt(),
            (height * 0.70).toInt()
        )

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val barcodeTask = barcodeScanner.process(image)
        val textTask = textRecognizer.process(image)

        // 두 작업이 모두 끝나야 프레임을 닫음
        com.google.android.gms.tasks.Tasks.whenAllComplete(barcodeTask, textTask)
            .addOnCompleteListener { imageProxy.close() }

        // --- [분석 1] 바코드 처리 ---
        barcodeTask.addOnSuccessListener { barcodes ->
            if (isApiLoading) return@addOnSuccessListener

            for (barcode in barcodes) {
                val barcodeValue = barcode.rawValue?.trim() ?: continue

                if (barcodeValue.isNotEmpty()) {

                    if (edt_name.text.isEmpty() || edt_name.text.toString().contains("중")) {
                        isApiLoading = true
                        runOnUiThread {
                            edt_name.setText("상품 정보를 가져오는 중...")
                            fetchProductName(barcodeValue)
                        }
                        break
                    }
                }
            }
        }

        // --- [분석 2] 유통기한 정밀 감별 처리 ---
        textTask.addOnSuccessListener { visionText ->
            for (block in visionText.textBlocks) {
                for (line in block.lines) {
                    // A. ROI 영역 체크: 중앙 박스 안에 들어온 텍스트인가?
                    val lineBox = line.boundingBox ?: continue
                    if (!android.graphics.Rect.intersects(roiRect, lineBox)) continue

                    val originalText = line.text.uppercase().replace(" ", "")

                    // B. 제외 키워드 필터링: 제조번호, 전화번호 등 노이즈 제거
                    if (originalText.contains("제조") || originalText.contains("LOT") ||
                        originalText.contains("TEL") || originalText.contains("고객")) continue

                    // C. 강력한 정규식: 앞뒤에 숫자가 없는 순수한 6/8자리 혹은 구분자가 있는 날짜만 추출
                    val datePattern = Regex("""(?<!\d)(\d{8})(?!\d)|(?<!\d)(\d{6})(?!\d)|(\d{4}[.\-/]\d{2}[.\-/]\d{2})|(\d{2}[.\-/]\d{2}[.\-/]\d{2})""")
                    val match = datePattern.find(originalText)

                    match?.let {
                        val standardDate = convertToStandardDate(it.value)

                        if (standardDate != null) {
                            runOnUiThread {
                                // D. 최종 입력: 비어있을 때만 입력
                                if (edt_expiry_date.text.isEmpty()) {
                                    edt_expiry_date.setText(standardDate)
                                }
                            }
                            return@addOnSuccessListener // 성공하면 해당 프레임 분석 종료
                        }
                    }
                }
            }
        }
    }

    /**
     * 식품안전나라 API를 호출하여 바코드 번호에 해당하는 제품명을 가져옴
     * @param barcode 스캔된 바코드 문자열
     */
    private fun fetchProductName(barcode: String) {
        val retrofit = Retrofit.Builder()
            .baseUrl("http://openapi.foodsafetykorea.go.kr/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(FoodApiService::class.java)
        val apiKey = "6905946c5e234e6a9f76"

        // 서버가 원하는 규격대로 주소를 직접 만든다.
        val fullUrl = "http://openapi.foodsafetykorea.go.kr/api/$apiKey/C005/json/1/1/BAR_CD=$barcode"

        Log.d("API_CHECK_URL", "보내는 전체 주소: $fullUrl")

        service.getProductByUrl(fullUrl).enqueue(object : Callback<FoodApiResponse> {
            override fun onResponse(call: Call<FoodApiResponse>, response: Response<FoodApiResponse>) {
                isApiLoading = false

                if (response.isSuccessful) {
                    val productInfo = response.body()?.C005?.row?.get(0)
                    runOnUiThread {
                        if (productInfo != null) {
                            // 드디어 신라면이 들어오는 순간!
                            edt_name.setText(productInfo.PRDLST_NM)
                        } else {
                            edt_name.setText("상품 찾기 실패! 직접 작성해 주세요")
                        }
                    }
                }
            }

            override fun onFailure(call: Call<FoodApiResponse>, t: Throwable) {
                isApiLoading = false
                runOnUiThread { edt_name.setText("연동 실패") }
            }
        })
    }


    /**
     * 날짜 유효성 및 현실성 검증 로직
     */
    private fun convertToStandardDate(input: String): String? {
        val digits = input.replace(Regex("[^0-9]"), "")
        val year: Int
        val month: Int
        val day: Int

        try {
            when (digits.length) {
                8 -> {
                    year = digits.substring(0, 4).toInt()
                    month = digits.substring(4, 6).toInt()
                    day = digits.substring(6, 8).toInt()
                }
                6 -> {
                    // 2000년대라고 가정 (예: 260125 -> 2026)
                    year = 2000 + digits.substring(0, 2).toInt()
                    month = digits.substring(2, 4).toInt()
                    day = digits.substring(4, 6).toInt()
                }
                else -> return null
            }

            // --- 현실성 체크 (Sanity Check) ---
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

            // 1. 연도 제한: 현재 기준 -2년부터 미래 15년까지만 허용 (예: 2024~2041)
            if (year !in (currentYear - 2)..(currentYear + 15)) return null

            // 2. 월/일 범위 제한
            if (month !in 1..12 || day !in 1..31) return null

            // 날짜 포맷팅: yyyy.MM.dd 형식
            return "%04d.%02d.%02d".format(year, month, day)
        } catch (e: Exception) {
            return null
        }
    }

    // 권한 확인 함수
    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    // 권한 요청 결과 처리
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && allPermissionsGranted()) {
            startCamera()
        }
    }

    // 메모리 누수 방지를 위해 엔진 및 스레드 종료
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        textRecognizer.close()
        barcodeScanner.close()
    }

    companion object {
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }
}
