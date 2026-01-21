package com.example.mlkittest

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

class MainActivity : AppCompatActivity() {

    private lateinit var viewFinder: PreviewView
    private lateinit var edtProductName: EditText
    private lateinit var edtExpiryDate: EditText
    private lateinit var btnRegister: Button
    private lateinit var cameraExecutor: ExecutorService

    // 인식기 선언 (텍스트 & 바코드)
    private val textRecognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    private val barcodeScanner = BarcodeScanning.getClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 뷰 연결
        viewFinder = findViewById(R.id.viewFinder)
        edtProductName = findViewById(R.id.edtProductName)
        edtExpiryDate = findViewById(R.id.edtExpiryDate)
        btnRegister = findViewById(R.id.btnRegister)

        // 1. 카메라 권한 확인
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, 10)
        }

        // 등록 버튼 클릭 시
        btnRegister.setOnClickListener {
            val name = edtProductName.text.toString()
            val date = edtExpiryDate.text.toString()

            if (name.isNotEmpty() && date.isNotEmpty()) {
                // TODO: DB 팀원의 저장 함수 호출 (예: dbTeam.save(name, date))
                Toast.makeText(this, "등록 성공: $name / $date", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "상품명과 유통기한을 모두 입력해주세요.", Toast.LENGTH_SHORT).show()
            }
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // 미리보기 설정
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            // 실시간 이미지 분석 설정
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Log.e("CameraX", "바인딩 실패", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: return
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        // --- 1. 바코드 분석 (상품명 칸) ---
        barcodeScanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    val barcodeValue = barcode.rawValue ?: ""
                    if (barcodeValue.isNotEmpty() && edtProductName.text.isEmpty()) {
                        runOnUiThread {
                            edtProductName.setText(barcodeValue)
                        }
                    }
                }
            }

        // --- 2. 텍스트 분석 (유통기한 칸) ---
        textRecognizer.process(image)
            .addOnSuccessListener { visionText ->
                val resultText = visionText.text.replace(" ", "")
                val datePattern = Regex("""(\d{4}[.\-/]\d{2}[.\-/]\d{2})|(\d{2}[.\-/]\d{2}[.\-/]\d{2})|(\d{8})|(\d{6})""")
                val match = datePattern.find(resultText)

                match?.let {
                    val standardDate = convertToStandardDate(it.value)
                    if (standardDate != null && edtExpiryDate.text.isEmpty()) {
                        runOnUiThread {
                            edtExpiryDate.setText(standardDate)
                        }
                    }
                }
            }
            .addOnCompleteListener {
                imageProxy.close() // 분석 종료 후 반드시 닫기
            }
    }

    // 날짜를 YYYY-MM-DD 형식으로 변환
    private fun convertToStandardDate(rawDate: String): String? {
        val digits = rawDate.filter { it.isDigit() }
        return try {
            when (digits.length) {
                8 -> "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
                6 -> "20${digits.substring(0, 2)}-${digits.substring(2, 4)}-${digits.substring(4, 6)}"
                else -> null
            }
        } catch (e: Exception) { null }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && allPermissionsGranted()) {
            startCamera()
        }
    }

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