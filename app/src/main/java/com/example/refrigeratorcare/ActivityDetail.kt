package com.example.refrigeratorcare

import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.refrigeratorcare.data.ProductDBHelper
import com.example.refrigeratorcare.util.DateUtils

class ActivityDetail : AppCompatActivity() {
    private lateinit var dbHelper: ProductDBHelper

    private lateinit var edtDDay: EditText
    private lateinit var edtName: EditText
    private lateinit var edtExpiryDate: EditText
    private lateinit var edtNum: EditText

    private lateinit var btnBack: View
    private lateinit var btnDelete: View
    private lateinit var btnSave: View

    private lateinit var product: Product
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        dbHelper = ProductDBHelper(this)


        // view 연결 (XML에 실제 존재하는 id만)
        btnBack = findViewById(R.id.btn_back)
        btnDelete = findViewById(R.id.btn_delete)
        btnSave = findViewById(R.id.btn_save)

        edtDDay = findViewById(R.id.edt_d_day)
        edtName = findViewById(R.id.edt_name)
        edtExpiryDate = findViewById(R.id.edt_expiry_date)
        edtNum = findViewById(R.id.edt_num)

        // 데이터 받기
        product = intent.getSerializableExtra("product") as Product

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
            } else {
                // 수정 완료
                val updatedProduct = product.copy(
                    name = edtName.text.toString(),
                    expiryDate = edtExpiryDate.text.toString(),
                    quantity = edtNum.text.toString().toInt()
                )

                dbHelper.updateProduct(updatedProduct)
                finish()

            }
        }

        // 삭제 버튼
        btnDelete.setOnClickListener {
            showDeleteDialog()
        }
    }

    private fun bindProduct() {
        edtDDay.setText(DateUtils.calculateDday(product.expiryDate))
        edtName.setText(product.name)
        edtExpiryDate.setText(product.expiryDate)
        edtNum.setText(product.quantity.toString())
    }

    private fun setEditMode(enable: Boolean) {
        isEditMode = enable

        edtName.isEnabled = enable
        edtExpiryDate.isEnabled = enable
        edtNum.isEnabled = enable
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
