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

        // 등록 버튼: 현재 입력된 상품명과 날짜를 확인하고 저장 로직으로 연결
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

    /**
     * 분석기 로직: 카메라 프레임에서 바코드와 텍스트를 찾아냄
     */
    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: return
        // 이미지 회전 정보 등을 포함하여 ML Kit용 InputImage 생성
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        // --- 분석 1. 바코드 (상품명 자동입력) ---
        barcodeScanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    val barcodeValue = barcode.rawValue ?: ""
                    // 값이 존재하고 아직 입력창이 비어있을 때만 입력
                    if (barcodeValue.isNotEmpty() && edt_name.text.isEmpty()) {
                        runOnUiThread {
                            edt_name.setText(barcodeValue)
                        }
                    }
                }
            }

        // --- 분석 2. 텍스트 인식 (유통기한 자동입력) ---
        textRecognizer.process(image)
            .addOnSuccessListener { visionText ->
                // 공백 제거 후 연속된 숫자 패턴 찾기
                val resultText = visionText.text.replace(" ", "")

                // 정규식: YYYYMMDD, YYMMDD, YYYY.MM.DD 등 다양한 날짜 형식 대응
                val datePattern = Regex("""(\d{4}[.\-/]\d{2}[.\-/]\d{2})|(\d{2}[.\-/]\d{2}[.\-/]\d{2})|(\d{8})|(\d{6})""")
                val match = datePattern.find(resultText)

                match?.let {
                    // 찾은 날짜를 표준 형식(YYYY-MM-DD)으로 변환
                    val standardDate = convertToStandardDate(it.value)
                    if (standardDate != null && edt_expiry_date.text.isEmpty()) {
                        runOnUiThread {
                            edt_expiry_date.setText(standardDate)
                        }
                    }
                }
            }
            .addOnCompleteListener {
                // 중요: 분석이 끝나면 imageProxy를 닫아야 다음 프레임이 들어옴
                imageProxy.close()
            }
    }

    /**
     * 날짜 문자열 정제: 8자리 혹은 6자리 숫자를 YYYY-MM-DD로 통일
     */
    private fun convertToStandardDate(rawDate: String): String? {
        // 숫자만 추출
        val digits = rawDate.filter { it.isDigit() }
        return try {
            when (digits.length) {
                8 -> "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
                6 -> "20${digits.substring(0, 2)}-${digits.substring(2, 4)}-${digits.substring(4, 6)}"
                else -> null
            }
        } catch (e: Exception) { null }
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