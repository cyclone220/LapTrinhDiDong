package com.example.thuvien

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.FileOutputStream

class DatabaseHelper(private val context: Context) : SQLiteOpenHelper(context, DB_NAME, null, 1) {

    companion object {
        const val DB_NAME = "QuanLyThuVien.db"
        const val ASSET_PATH = "database/$DB_NAME"
    }

    fun checkAndCopyDatabase() {
        val dbFile = context.getDatabasePath(DB_NAME)
        if (!dbFile.exists()) {
            try {
                dbFile.parentFile?.mkdirs()
                context.assets.open(ASSET_PATH).use { input ->
                    FileOutputStream(dbFile).use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- BOOK CONTROLLERS ---
    fun getAllBooks(): List<Book> {
        val list = mutableListOf<Book>()
        val db = SQLiteDatabase.openDatabase(context.getDatabasePath(DB_NAME).path, null, SQLiteDatabase.OPEN_READONLY)
        val cursor = db.rawQuery(
            """
            SELECT s.MaSach, s.TenSach, t.HoTen 
            FROM Sach s 
            LEFT JOIN TacGia t ON s.MaTacGia = t.MaTacGia
            """.trimIndent(), null
        )
        if (cursor.moveToFirst()) {
            do {
                list.add(
                    Book(
                        id = cursor.getString(0),
                        title = cursor.getString(1),
                        author = cursor.getString(2) ?: "Unknown"
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return list
    }

    fun addBook(book: Book, authorName: String, categoryName: String?) {
        val db = SQLiteDatabase.openDatabase(
            context.getDatabasePath(DB_NAME).path,
            null,
            SQLiteDatabase.OPEN_READWRITE
        )

        try {
            db.beginTransaction()

            // 1. Kiểm tra/Thêm tác giả (Dùng chung db)
            var authorId = getAuthorIdByName(db, authorName)
            if (authorId == null) {
                authorId = addAuthor(db, authorName) // Truyền db vào đây
            }

            // 2. Kiểm tra/Thêm thể loại (Dùng chung db)
            var categoryId: String? = null
            if (!categoryName.isNullOrBlank()) {
                categoryId = getCategoryIdByName(db, categoryName)
                if (categoryId == null) {
                    categoryId = addCategory(db, categoryName) // Truyền db vào đây
                }
            }

            // 3. Thêm sách
            val sql = "INSERT INTO Sach (MaSach, TenSach, MaTacGia, MaTheLoai) VALUES (?, ?, ?, ?)"
            db.execSQL(sql, arrayOf(book.id, book.title, authorId, categoryId))

            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        } finally {
            db.endTransaction()
            db.close()
        }
    }

    fun updateBook(book: Book, authorName: String) {
        val db = SQLiteDatabase.openDatabase(
            context.getDatabasePath(DB_NAME).path,
            null,
            SQLiteDatabase.OPEN_READWRITE
        )

        try {
            // Kiểm tra tác giả
            var authorId = getAuthorIdByName(db, authorName)
            if (authorId == null) {
                authorId = addAuthor(db, authorName) // dùng db hiện tại
            }

            val sql = "UPDATE Sach SET TenSach = ?, MaTacGia = ? WHERE MaSach = ?"
            db.execSQL(sql, arrayOf(book.title, authorId, book.id))
        } finally {
            db.close()
        }
    }

    fun deleteBook(book: Book) {
        val db = SQLiteDatabase.openDatabase(
            context.getDatabasePath(DB_NAME).path,
            null,
            SQLiteDatabase.OPEN_READWRITE
        )

        val sql = "DELETE FROM Sach WHERE MaSach = ?"
        db.execSQL(sql, arrayOf(book.id))
        db.close()
    }

    // --- AUTHOR CONTROLLERS ---
    fun getAuthorIdByName(db: SQLiteDatabase, name: String): String? {
        val cursor = db.rawQuery("SELECT MaTacGia FROM TacGia WHERE HoTen = ?", arrayOf(name))
        val id = if (cursor.moveToFirst()) cursor.getString(0) else null
        cursor.close()
        return id
    }

    fun addAuthor(db: SQLiteDatabase, name: String): String {
        val cursor = db.rawQuery("SELECT MAX(CAST(substr(MaTacGia, 3) AS INTEGER)) FROM TacGia", null)
        var maxId = 0
        if (cursor.moveToFirst()) {
            maxId = cursor.getInt(0)
        }
        cursor.close()

        val newId = "TG" + String.format("%05d", maxId + 1)
        db.execSQL("INSERT INTO TacGia (MaTacGia, HoTen) VALUES (?, ?)", arrayOf(newId, name))
        return newId
    }

    // --- CATEGORY CONTROLLERS ---
    fun getCategoryIdByName(db: SQLiteDatabase, name: String): String? {
        val cursor = db.rawQuery("SELECT MaTheLoai FROM TheLoai WHERE TenTheLoai = ?", arrayOf(name))
        val id = if (cursor.moveToFirst()) cursor.getString(0) else null
        cursor.close()
        return id
    }

    fun addCategory(db: SQLiteDatabase, name: String): String {
        val cursor = db.rawQuery("SELECT MAX(CAST(substr(MaTheLoai, 3) AS INTEGER)) FROM TheLoai", null)
        var maxId = 0
        if (cursor.moveToFirst()) {
            maxId = cursor.getInt(0)
        }
        cursor.close()

        val newId = "TL" + String.format("%05d", maxId + 1)
        db.execSQL("INSERT INTO TheLoai (MaTheLoai, TenTheLoai) VALUES (?, ?)", arrayOf(newId, name))
        return newId
    }

    // --- LOGIN ---
    fun checkLogin(taiKhoan: String, matKhau: String): UserRole {
        var role = UserRole.GUEST
        val db = SQLiteDatabase.openDatabase(context.getDatabasePath(DB_NAME).path, null, SQLiteDatabase.OPEN_READONLY)
        val cursor = db.rawQuery(
            "SELECT QuyenQuanLy FROM ThongTinDangNhap WHERE TaiKhoan = ? AND MatKhau = ?",
            arrayOf(taiKhoan, matKhau)
        )
        if (cursor.moveToFirst()) {
            role = if (cursor.getInt(0) == 1) UserRole.ADMIN else UserRole.GUEST
        }
        cursor.close()
        db.close()
        return role
    }

    fun isValidUser(taiKhoan: String, matKhau: String): Boolean {
        val db = SQLiteDatabase.openDatabase(context.getDatabasePath(DB_NAME).path, null, SQLiteDatabase.OPEN_READONLY)
        val cursor = db.rawQuery(
            "SELECT 1 FROM ThongTinDangNhap WHERE TaiKhoan = ? AND MatKhau = ?",
            arrayOf(taiKhoan, matKhau)
        )
        val exists = cursor.moveToFirst()
        cursor.close()
        db.close()
        return exists
    }

    override fun onCreate(db: SQLiteDatabase?) {}
    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {}
}