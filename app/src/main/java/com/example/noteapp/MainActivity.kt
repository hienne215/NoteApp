package com.example.noteapp

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Bảng màu Modern Pro
val DeepBlue = Color(0xFF1A237E)
val LightBlue = Color(0xFF3949AB)
val EmeraldGreen = Color(0xFF00C853)
val SoftWhite = Color(0xFFF8FAFC)
val CardBg = Color(0xFFFFFFFF)

class MainActivity : ComponentActivity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = DeepBlue,
                    secondary = EmeraldGreen,
                    background = SoftWhite
                )
            ) {
                var screenState by remember { mutableStateOf(if (auth.currentUser != null) 2 else 0) }
                var user by remember { mutableStateOf(auth.currentUser) }

                Surface(modifier = Modifier.fillMaxSize()) {
                    when (screenState) {
                        0 -> LoginScreen(onLoginSuccess = { user = auth.currentUser; screenState = 2 }, onGoToRegister = { screenState = 1 })
                        1 -> RegisterScreen(onRegisterSuccess = { screenState = 0 }, onGoToLogin = { screenState = 0 })
                        2 -> NoteScreen(
                            db = db,
                            isAdmin = user?.email == "test@gmail.com",
                            currentUserId = user?.uid ?: "",
                            currentUserEmail = user?.email ?: "",
                            onLogout = { auth.signOut(); user = null; screenState = 0 }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteScreen(db: FirebaseFirestore, isAdmin: Boolean, currentUserId: String, currentUserEmail: String, onLogout: () -> Unit) {
    var notes by remember { mutableStateOf(listOf<Note>()) }
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> selectedImageUri = uri }

    LaunchedEffect(Unit) {
        db.collection("notes").addSnapshotListener { value, _ ->
            if (value != null) notes = value.toObjects(Note::class.java)
        }
    }

    Scaffold(
        containerColor = SoftWhite,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("HỆ THỐNG GHI CHÚ", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = DeepBlue)
                            Text("Xin chào, ${currentUserEmail.split("@")[0]}", fontSize = 12.sp, color = Color.Gray)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.clip(CircleShape).background(Color.Red.copy(alpha = 0.1f))
                        ) {
                            Icon(Icons.Default.Logout, null, tint = Color.Red)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
                HorizontalDivider(thickness = 1.dp, color = Color.LightGray.copy(alpha = 0.3f))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingNoteId = null; title = ""; description = ""; selectedImageUri = null; showForm = true },
                containerColor = DeepBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
            ) { Icon(Icons.Default.Add, "Add", modifier = Modifier.size(30.dp)) }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(notes) { note ->
                Surface(
                    modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    color = CardBg
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        if (note.imageUrl.isNotEmpty()) {
                            AsyncImage(
                                model = note.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.size(90.dp).clip(RoundedCornerShape(20.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(16.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DeepBlue)
                            Spacer(Modifier.height(4.dp))
                            ExpandableText(text = note.description)

                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = EmeraldGreen.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    " Tác giả: ${note.userEmail} ",
                                    fontSize = 10.sp,
                                    color = EmeraldGreen,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }

                        if (isAdmin || note.userId == currentUserId) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = {
                                    title = note.title; description = note.description
                                    editingNoteId = note.id
                                    selectedImageUri = if (note.imageUrl.isNotEmpty()) Uri.parse(note.imageUrl) else null
                                    showForm = true
                                }) { Icon(Icons.Default.Edit, "Edit", tint = DeepBlue) }

                                IconButton(onClick = { db.collection("notes").document(note.id).delete() }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = Color.Red.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showForm) {
            AlertDialog(
                onDismissRequest = { showForm = false },
                shape = RoundedCornerShape(30.dp),
                containerColor = Color.White,
                title = { Text(if (editingNoteId == null) "Tạo Ghi Chú Mới" else "Sửa Ghi Chú", fontWeight = FontWeight.Bold, color = DeepBlue) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = title, onValueChange = { title = it },
                            label = { Text("Tiêu đề") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = description, onValueChange = { description = it },
                            label = { Text("Nội dung chi tiết") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { launcher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if(selectedImageUri != null) "Đã chọn 1 ảnh" else "Thêm hình ảnh")
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (title.isNotEmpty()) {
                                val id = editingNoteId ?: db.collection("notes").document().id
                                val note = Note(id, title, description, selectedImageUri?.toString() ?: "", currentUserId, currentUserEmail)
                                db.collection("notes").document(id).set(note)
                                showForm = false
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepBlue)
                    ) { Text("XÁC NHẬN") }
                }
            )
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onGoToRegister: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepBlue, LightBlue)))) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Default.LockPerson, null, modifier = Modifier.size(80.dp), tint = Color.White)
            Text("WELCOME", fontWeight = FontWeight.Black, fontSize = 32.sp, color = Color.White)
            Spacer(Modifier.height(32.dp))
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().shadow(12.dp)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        label = { Text("Mật khẩu") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { IconButton(onClick = { passwordVisible = !passwordVisible }) { Icon(if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null) } },
                        singleLine = true
                    )
                    Button(onClick = {
                        if (email.isNotEmpty() && password.isNotEmpty()) {
                            FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                                .addOnSuccessListener { onLoginSuccess() }
                                .addOnFailureListener { Toast.makeText(context, "Lỗi đăng nhập!", Toast.LENGTH_SHORT).show() }
                        }
                    }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(56.dp), shape = RoundedCornerShape(12.dp)) { Text("ĐĂNG NHẬP") }
                }
            }
            TextButton(onClick = onGoToRegister) { Text("Chưa có tài khoản? Đăng ký", color = Color.White) }
        }
    }
}

@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onGoToLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(EmeraldGreen, Color(0xFF004D40))))) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("SIGN UP", fontWeight = FontWeight.Black, fontSize = 32.sp, color = Color.White)
            Spacer(Modifier.height(32.dp))
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Mật khẩu") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(12.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = confirmPass, onValueChange = { confirmPass = it }, label = { Text("Xác nhận") }, modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(12.dp), singleLine = true)
                    Button(onClick = {
                        if (password == confirmPass && email.isNotEmpty()) {
                            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                                .addOnSuccessListener { onRegisterSuccess() }
                                .addOnFailureListener { Toast.makeText(context, "Lỗi đăng ký!", Toast.LENGTH_SHORT).show() }
                        }
                    }, modifier = Modifier.fillMaxWidth().padding(top = 24.dp).height(56.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)) { Text("TẠO TÀI KHOẢN") }
                }
            }
            TextButton(onClick = onGoToLogin) { Text("Đã có tài khoản? Đăng nhập", color = Color.White) }
        }
    }
}

@Composable
fun ExpandableText(text: String) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.animateContentSize()) {
        Text(text = text, maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis, color = Color.DarkGray, fontSize = 14.sp)
        if (text.length > 40) {
            Text(
                text = if (expanded) "Thu gọn" else "...Xem thêm",
                color = DeepBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clickable { expanded = !expanded }.padding(top = 2.dp)
            )
        }
    }
}