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
        private const val DB_VERSION = 2

        private const val TABLE_PRODUCT = "product"
        private const val COL_ID = "id"
        private const val COL_NAME = "name"
        private const val COL_EXPIRY_DATE = "expiry_date"
        private const val COL_QUANTITY = "quantity"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PRODUCT (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_EXPIRY_DATE TEXT NOT NULL,
                $COL_QUANTITY INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCT")
        onCreate(db)
    }

    fun insertProduct(product: Product) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAME, product.name)
            put(COL_EXPIRY_DATE, product.expiryDate)
            put(COL_QUANTITY, product.quantity)
        }
        db.insert(TABLE_PRODUCT, null, values)
        db.close()
    }

    fun getAllProducts(): List<Product> {
        val list = mutableListOf<Product>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_PRODUCT ORDER BY $COL_EXPIRY_DATE ASC",
            null
        )


        if (cursor.moveToFirst()) {
            do {
                list.add(
                    Product(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                        name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                        expiryDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPIRY_DATE)),
                        quantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY))
                    )
                )
            } while (cursor.moveToNext())
        }

        cursor.close()
        db.close()
        return list
    }

    fun updateProduct(product: Product) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAME, product.name)
            put(COL_EXPIRY_DATE, product.expiryDate)
            put(COL_QUANTITY, product.quantity)
        }

        db.update(
            TABLE_PRODUCT,
            values,
            "$COL_ID = ?",
            arrayOf(product.id.toString())
        )
        db.close()
    }

    fun deleteProduct(id: Int) {
        val db = writableDatabase
        db.delete(TABLE_PRODUCT, "$COL_ID = ?", arrayOf(id.toString()))
        db.close()
    }

    fun getProductById(id: Int): Product? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PRODUCT,
            null,
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        )

        val product =
            if (cursor.moveToFirst()) {
                Product(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                    expiryDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPIRY_DATE)),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUANTITY))
                )
            } else null

        cursor.close()
        db.close()
        return product
    }
}
