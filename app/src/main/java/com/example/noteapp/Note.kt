package com.example.noteapp

data class Note(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val userId: String = "",    // ID người đăng
    val userEmail: String = ""  // Email người đăng để hiển thị
)