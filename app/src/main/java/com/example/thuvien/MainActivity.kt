package com.example.thuvien

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.thuvien.ui.theme.ThuVienTheme

// Role người dùng
enum class UserRole { GUEST, ADMIN }

// Model Book
data class Book(val id: String, val title: String, val author: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Khởi tạo DatabaseHelper
        val dbHelper = DatabaseHelper(this)
        dbHelper.checkAndCopyDatabase()

        enableEdgeToEdge()
        setContent {
            ThuVienTheme {
                LibraryApp(dbHelper)
            }
        }
    }
}

@Composable
fun LibraryApp(dbHelper: DatabaseHelper) {
    val context = LocalContext.current

    // --- State quản lý người dùng và sách ---
    var currentUserRole by remember { mutableStateOf(UserRole.GUEST) }
    var currentUserName by remember { mutableStateOf("") }
    var bookList by remember { mutableStateOf(dbHelper.getAllBooks()) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            if (currentUserRole == UserRole.ADMIN) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                }
            }
        }
    ) { innerPadding ->
        LibraryHomeScreen(
            modifier = Modifier.padding(innerPadding),
            books = bookList,
            userRole = currentUserRole,
            userName = currentUserName,
            dbHelper = dbHelper,
            onRoleChange = { role, name ->
                currentUserRole = role
                currentUserName = name
            },
            onBooksUpdated = { updatedBooks ->
                bookList = updatedBooks // cập nhật state ở parent
            }
        )
    }

    // --- Add Book Dialog ---
    if (showAddDialog) {
        AddBookDialog(
            dbHelper = dbHelper,
            onDismiss = { showAddDialog = false },
            onBooksUpdated = { updatedBooks ->
                bookList = updatedBooks
                showAddDialog = false
            }
        )
    }
}

// --- Các Composable khác giữ nguyên ---
@Composable
fun LibraryHomeScreen(
    modifier: Modifier = Modifier,
    books: List<Book>,
    userRole: UserRole,
    userName: String,
    dbHelper: DatabaseHelper,
    onRoleChange: (UserRole, String) -> Unit,
    onBooksUpdated: (List<Book>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showLoginDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val filteredBooks = books.filter {
        it.title.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        // --- HEADER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (userRole == UserRole.GUEST) "THƯ VIỆN SỐ" else "Chào, $userName",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (userRole == UserRole.ADMIN) Color.Red else MaterialTheme.colorScheme.primary
            )

            // Nút login / logout
            IconButton(
                onClick = {
                    if (userRole == UserRole.GUEST) {
                        showLoginDialog = true
                    } else {
                        onRoleChange(UserRole.GUEST, "")
                        Toast.makeText(context, "Đã đăng xuất", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Icon(
                    imageVector = if (userRole == UserRole.GUEST) Icons.Default.AccountCircle else Icons.Default.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = if (userRole != UserRole.GUEST) Color.Green else Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- SEARCH ---
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Tìm kiếm sách...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // --- DANH SÁCH SÁCH ---
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredBooks) { book ->
                BookCard(
                    book = book,
                    isAdmin = userRole == UserRole.ADMIN,
                    dbHelper = dbHelper,
                    onBooksUpdated = { updatedBooks ->
                        onBooksUpdated(updatedBooks)
                    }
                )
            }
        }
    }

    // --- LOGIN DIALOG ---
    if (showLoginDialog) {
        var userTxt by remember { mutableStateOf("") }
        var passTxt by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            title = { Text("Đăng nhập") },
            text = {
                Column {
                    OutlinedTextField(
                        value = userTxt,
                        onValueChange = { userTxt = it },
                        label = { Text("Tài khoản") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passTxt,
                        onValueChange = { passTxt = it },
                        label = { Text("Mật khẩu") },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val role = dbHelper.checkLogin(userTxt.trim(), passTxt.trim())
                    if (dbHelper.isValidUser(userTxt.trim(), passTxt.trim())) {
                        onRoleChange(role, userTxt.trim())
                        showLoginDialog = false
                        Toast.makeText(context, "Chào mừng $userTxt", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Sai tài khoản/mật khẩu", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("OK") }
            }
        )
    }
}

@Composable
fun BookCard(
    book: Book,
    isAdmin: Boolean,
    dbHelper: DatabaseHelper,
    onBooksUpdated: (List<Book>) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isAdmin) 240.dp else 200.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.LightGray)
            )
            Text(text = book.title, fontWeight = FontWeight.Bold)
            Text(text = book.author, fontSize = 12.sp)

            if (isAdmin) {
                Row {
                    EditBookButton(
                        book = book,
                        dbHelper = dbHelper,
                        onBooksUpdated = onBooksUpdated
                    )

                    DeleteBookButton(
                        book = book,
                        dbHelper = dbHelper,
                        onBooksUpdated = onBooksUpdated
                    )
                }
            }
        }
    }
}
@Composable
fun EditBookButton(
    book: Book,
    dbHelper: DatabaseHelper,
    onBooksUpdated: (List<Book>) -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }

    // Nút Edit
    IconButton(onClick = { showEditDialog = true }) {
        Icon(Icons.Default.Edit, contentDescription = "Edit")
    }

    if (showEditDialog) {
        var newTitle by remember { mutableStateOf(book.title) }
        var newAuthor by remember { mutableStateOf(book.author) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Chỉnh sửa sách") },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Tên sách") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newAuthor,
                        onValueChange = { newAuthor = it },
                        label = { Text("Tên tác giả") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val updatedBook = Book(book.id, newTitle, newAuthor)
                        dbHelper.updateBook(updatedBook, newAuthor)
                        onBooksUpdated(dbHelper.getAllBooks()) // refresh danh sách
                        Toast.makeText(context, "Đã cập nhật sách ${book.title}", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Lỗi khi cập nhật: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    showEditDialog = false
                }) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}
@Composable
fun DeleteBookButton(
    book: Book,
    dbHelper: DatabaseHelper,
    onBooksUpdated: (List<Book>) -> Unit
) {
    val context = LocalContext.current
    var showConfirmDialog by remember { mutableStateOf(false) }

    // Nút Delete
    IconButton(onClick = { showConfirmDialog = true }) {
        Icon(Icons.Default.Delete, contentDescription = "Delete")
    }

    // Dialog xác nhận
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Xác nhận xóa") },
            text = { Text("Bạn có chắc chắn muốn xóa sách \"${book.title}\" không?") },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        dbHelper.deleteBook(book)
                        onBooksUpdated(dbHelper.getAllBooks()) // cập nhật UI
                        Toast.makeText(context, "Đã xóa sách ${book.title}", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Lỗi khi xóa: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    showConfirmDialog = false
                }) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}
@Composable
fun AddBookDialog(
    dbHelper: DatabaseHelper,
    onDismiss: () -> Unit,
    onBooksUpdated: (List<Book>) -> Unit
) {
    var bookTitle by remember { mutableStateOf("") }
    var bookId by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf("") }
    var categoryName by remember { mutableStateOf("") }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm sách mới") },
        text = {
            Column {
                OutlinedTextField(
                    value = bookId,
                    onValueChange = { bookId = it },
                    label = { Text("Mã sách (tự động nếu để trống)") }
                )
                OutlinedTextField(
                    value = bookTitle,
                    onValueChange = { bookTitle = it },
                    label = { Text("Tên sách") }
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text("Tên tác giả") }
                )
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Tên thể loại (tùy chọn)") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (bookTitle.isNotBlank() && authorName.isNotBlank()) {
                    try {
                        // Nếu bookId trống, dbHelper sẽ sinh ID tự động
                        val finalBookId =  bookId
                        val newBook = Book(finalBookId, bookTitle, authorName)
                        dbHelper.addBook(newBook, authorName, categoryName.ifBlank { null })

                        Toast.makeText(context, "Thêm sách thành công!", Toast.LENGTH_SHORT).show()
                        onBooksUpdated(dbHelper.getAllBooks())
                        onDismiss()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Vui lòng nhập tên sách và tác giả", Toast.LENGTH_SHORT).show()
                }
            }) {
                Text("Thêm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}