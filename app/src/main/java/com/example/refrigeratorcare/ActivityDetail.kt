package com.example.refrigeratorcare.ui.detail

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.refrigeratorcare.Product
import com.example.refrigeratorcare.R

class ActivityDetail : AppCompatActivity() {

    private lateinit var edtDDay: EditText
    private lateinit var edtName: EditText
    private lateinit var edtExpiryDate: EditText
    private lateinit var edtNum: EditText

    private lateinit var btnBack: Button
    private lateinit var btnUpdate: Button
    private lateinit var btnDelete: Button
    private lateinit var btnSave: Button

    private lateinit var product: Product
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        findViewById<View>(R.id.btn_back).setOnClickListener {
            finish()
        }


        // view 연결
        edtDDay = findViewById(R.id.edt_d_day)
        edtName = findViewById(R.id.edt_name)
        edtExpiryDate = findViewById(R.id.edt_expiry_date)
        edtNum = findViewById(R.id.edt_num)

        btnBack = findViewById(R.id.btn_back)
        btnUpdate = findViewById(R.id.btn_update)
        btnDelete = findViewById(R.id.btn_delete)
        btnSave = findViewById(R.id.btn_save)

        // 데이터 받기
        product = intent.getSerializableExtra("product") as Product

        bindProduct()
        setEditMode(false)

        // 뒤로가기
        btnBack.setOnClickListener {
            finish()
        }

        // 수정 버튼 → 수정 모드
        btnUpdate.setOnClickListener {
            setEditMode(true)
        }

        // 저장 버튼 → 수정 완료
        btnSave.setOnClickListener {
            val updatedProduct = product.copy(
                name = edtName.text.toString(),
                expiryDate = edtExpiryDate.text.toString(),
                quantity = edtNum.text.toString().toInt()
            )

            // TODO: 나중에 DB 반영
            finish()
        }

        // 삭제 버튼
        btnDelete.setOnClickListener {
            showDeleteDialog()
        }
    }

    private fun bindProduct() {
        edtDDay.setText("D+${product.dDay}")
        edtName.setText(product.name)
        edtExpiryDate.setText(product.expiryDate)
        edtNum.setText(product.quantity.toString())
    }

    private fun setEditMode(enable: Boolean) {
        isEditMode = enable

        edtName.isEnabled = enable
        edtExpiryDate.isEnabled = enable
        edtNum.isEnabled = enable

        btnSave.visibility = if (enable) Button.VISIBLE else Button.GONE
        btnUpdate.visibility = if (enable) Button.GONE else Button.VISIBLE
    }

    private fun showDeleteDialog() {
        AlertDialog.Builder(this)
            .setMessage("상품을 정말 삭제할까요?\n삭제 시 복구가 어려울 수 있습니다.")
            .setPositiveButton("네") { _, _ ->
                // TODO: 나중에 DB 삭제
                finish()
            }
            .setNegativeButton("아니요", null)
            .show()
    }
}
