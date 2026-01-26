package com.example.refrigeratorcare

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.refrigeratorcare.data.ProductDBHelper
import com.example.refrigeratorcare.util.DateUtils

class ActivityDetail : AppCompatActivity() {
    private lateinit var dbHelper: ProductDBHelper
    private lateinit var product: Product
    private lateinit var btnBack: View
    private lateinit var tvName : TextView

    private lateinit var edtDDay: EditText
    private lateinit var edtName: EditText
    private lateinit var edtExpiryDate: EditText
    private lateinit var edtNum: EditText


    private lateinit var btnDelete: Button
    private lateinit var btnSave: Button

    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        dbHelper = ProductDBHelper(this)


        // view 연결
        btnBack = findViewById(R.id.btn_back)
        btnDelete = findViewById(R.id.btn_delete)
        btnSave = findViewById(R.id.btn_save)

        tvName = findViewById(R.id.tv_name)

        edtDDay = findViewById(R.id.edt_d_day)
        edtName = findViewById(R.id.edt_name)
        edtExpiryDate = findViewById(R.id.edt_expiry_date)
        edtNum = findViewById(R.id.edt_num)

        // 데이터 받기
        val productId = intent.getIntExtra("product_id", -1)
        if (productId == -1) {
            finish()
            return
        }

        product = dbHelper.getProductById(productId) ?: run {
            finish()
            return
        }

        bindProduct()
        setEditMode(false)

        // 뒤로가기
        btnBack.setOnClickListener {
            finish()
        }

        // 저장 버튼
        btnSave.setOnClickListener {
            if (!isEditMode) {
                // 수정 모드
                setEditMode(true)
                btnSave.setText("저장하기")
            } else {
                // 저장하기
                val updated = product.copy(
                    name = edtName.text.toString(),
                    quantity = edtNum.text.toString().toIntOrNull() ?:product.quantity,
                    expiryDate = edtExpiryDate.text.toString()

                )

                dbHelper.updateProduct(updated)
                product = updated
                finish()

            }
        }

        // 삭제 버튼
        btnDelete.setOnClickListener {
            if (!isEditMode) {
                showDeleteDialog() //삭제하기
            } else {
                setEditMode(false)
                bindProduct()
            }
        }
    }

    private fun bindProduct() {
        tvName.text = product.name
        edtDDay.setText(DateUtils.calculateDday(product.expiryDate))

        // [추가] 디데이 색상 설정
        val dDayColor = DateUtils.getDdayColor(this, product.expiryDate)
        edtDDay.setTextColor(dDayColor)

        edtName.setText(product.name)
        edtExpiryDate.setText(product.expiryDate)
        edtNum.setText(product.quantity.toString())
    }

    private fun setEditMode(enable: Boolean) {
        isEditMode = enable

        // 수정할 뷰 리스트
        val targetViews = listOf(edtName, edtNum, edtExpiryDate)

        targetViews.forEach { editText ->
            editText.isEnabled = enable
            editText.isFocusable = enable
            editText.isFocusableInTouchMode = enable

            // 텍스트 색상은 항상 진하게 유지 (enabled=false일 때 회색 방지)
            editText.setTextColor(android.graphics.Color.parseColor("#212121"))

            if (enable) {
                // [수정 모드] 테두리 박스 표시 + 패딩 주기
                editText.setBackgroundResource(android.R.drawable.editbox_background)
                // 박스가 생기면 글자가 테두리에 붙으므로 여백 확보 (단위: px)
                editText.setPadding(32, 0, 32, 0)
            } else {
                // [읽기 모드] 테두리 제거 + 패딩 제거
                editText.background = null
                editText.setPadding(0, 0, 0, 0)
            }
        }

        // 버튼 텍스트 변경
        btnSave.text = if (enable) "저장하기" else "수정하기"
        btnDelete.text = if (enable) "취소하기" else "삭제하기"
    }

    private fun saveProduct(){
        val updated = product.copy(
            name = edtName.text.toString(),
            quantity = edtNum.text.toString().toIntOrNull() ?:product.quantity,
            expiryDate = edtExpiryDate.text.toString()
        )
        dbHelper.updateProduct(updated)
        product = updated

        setEditMode(false)
        bindProduct()
    }

    private fun showDeleteDialog() {
        AlertDialog.Builder(this)
            .setMessage("상품을 정말 삭제할까요?\n삭제 시 복구가 어려울 수 있습니다.")
            .setPositiveButton("네") { _, _ ->
                dbHelper.deleteProduct(product.id)
                finish()
            }
            .setNegativeButton("아니요", null)
            .show()
    }
}
