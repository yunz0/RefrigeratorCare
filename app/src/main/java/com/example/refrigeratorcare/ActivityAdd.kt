package com.example.refrigeratorcare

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

/**
 * 상품 등록 화면: 바코드 스캔으로 상품 정보를, OCR로 유통기한을 자동 입력함
 */
class ActivityAdd : AppCompatActivity() { // 파일명에 맞춰 클래스명 변경

    // UI 요소 선언
    private lateinit var viewFinder: PreviewView
    private lateinit var edt_name: EditText
    private lateinit var edt_expiry_date: EditText
    private lateinit var btn_save: Button

    // 카메라 분석을 비동기로 처리하기 위한 스레드 풀
    private lateinit var cameraExecutor: ExecutorService

    // ML Kit 인식기 초기화
    // 1. 한글 인식이 가능한 텍스트 인식기 (유통기한용)
    private val textRecognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    // 2. 범용 바코드 스캐너 (상품명/바코드 번호용)
    private val barcodeScanner = BarcodeScanning.getClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add)

        // XML의 뷰들과 코드 연결
        viewFinder = findViewById(R.id.viewFinder)
        edt_name = findViewById(R.id.edt_name)
        edt_expiry_date = findViewById(R.id.edt_expiry_date)
        btn_save = findViewById(R.id.btn_save)

        // 1. 카메라 권한 확인
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            // 권한이 없으면 사용자에게 요청 (requestCode: 10)
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10)
        }

        // 저장 버튼: 현재 입력된 상품명과 날짜를 확인하고 저장 로직으로 연결
        btn_save.setOnClickListener {
            val name = edt_name.text.toString()
            val date = edt_expiry_date.text.toString()

            if (name.isNotEmpty() && date.isNotEmpty()) {
                // 저장 성공 토스트 (향후 이곳에 DB 저장 로직 추가 예정)
                Toast.makeText(this, "등록 성공: $name / $date", Toast.LENGTH_SHORT).show()
                finish() // 등록 후 화면 닫기
            } else {
                Toast.makeText(this, "상품명과 유통기한을 모두 입력해주세요.", Toast.LENGTH_SHORT).show()
            }
        }

        // 싱글 스레드 익스큐터 생성 (이미지 분석이 메인 스레드를 방해하지 않게 함)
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

        // 1. ROI (관심 영역) 설정 - 이미지 해상도 기준 중앙 영역
        val width = imageProxy.width
        val height = imageProxy.height
        val roiRect = android.graphics.Rect(
            (width * 0.15).toInt(),
            (height * 0.3).toInt(),
            (width * 0.85).toInt(),
            (height * 0.7).toInt()
        )

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val barcodeTask = barcodeScanner.process(image)
        val textTask = textRecognizer.process(image)

        // 두 작업이 모두 끝나야 프레임을 닫음
        com.google.android.gms.tasks.Tasks.whenAllComplete(barcodeTask, textTask)
            .addOnCompleteListener { imageProxy.close() }

        // --- [분석 1] 바코드 처리 ---
        barcodeTask.addOnSuccessListener { barcodes ->
            for (barcode in barcodes) {
                val barcodeValue = barcode.rawValue ?: continue
                if (barcodeValue.isNotEmpty()) {
                    runOnUiThread {
                        if (edt_name.text.isEmpty()) edt_name.setText(barcodeValue)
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
                                    // 여기에 진동 피드백(Vibrate)을 넣으면 UX가 좋아집니다.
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

            return "%04d-%02d-%02d".format(year, month, day)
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