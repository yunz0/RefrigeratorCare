package com.example.refrigeratorcare.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.refrigeratorcare.Product

class ProductDBHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "refrigerator.db"
        private const val DB_VERSION = 1

        private const val TABLE_PRODUCT = "product"

        private const val COL_ID = "id"
        private const val COL_NAME = "name"
        private const val COL_EXPIRY_DATE = "expiry_date"
        private const val COL_QUANTITY = "quantity"
        private const val COL_D_DAY = "d_day"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_PRODUCT (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_EXPIRY_DATE TEXT NOT NULL,
                $COL_QUANTITY INTEGER NOT NULL,
                $COL_D_DAY INTEGER NOT NULL
            )
        """.trimIndent()

        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCT")
        onCreate(db)
    }

    // 추가
    fun insertProduct(product: Product) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAME, product.name)
            put(COL_EXPIRY_DATE, product.expiryDate)
            put(COL_QUANTITY, product.quantity)
            put(COL_D_DAY, product.dDay)
        }
        db.insert(TABLE_PRODUCT, null, values)
        db.close()
    }

    // 전체 조회
    fun getAllProducts(): List<Product> {
        val list = mutableListOf<Product>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_PRODUCT ORDER BY $COL_D_DAY ASC",
            null
        )

        if (cursor.moveToFirst()) {
            do {
                val product = Product(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                    expiryDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPIRY_DATE)),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY)),
                    dDay = cursor.getInt(cursor.getColumnIndexOrThrow(COL_D_DAY))
                )
                list.add(product)
            } while (cursor.moveToNext())
        }

        cursor.close()
        db.close()
        return list
    }

    // 수정
    fun updateProduct(product: Product) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAME, product.name)
            put(COL_EXPIRY_DATE, product.expiryDate)
            put(COL_QUANTITY, product.quantity)
            put(COL_D_DAY, product.dDay)
        }

        db.update(
            TABLE_PRODUCT,
            values,
            "$COL_ID = ?",
            arrayOf(product.id.toString())
        )
        db.close()
    }

    // 삭제
    fun deleteProduct(id: Int) {
        val db = writableDatabase
        db.delete(
            TABLE_PRODUCT,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
        db.close()
    }
}
