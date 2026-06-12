package com.example.mostrarrevistauteq.Modelos

data class Issues(
    val issue_id: String,
    val volume: String,
    val number: String,
    val year: String,
    val date_published: String,
    val title: String,
    val doi: String,
    val cover: String
)
