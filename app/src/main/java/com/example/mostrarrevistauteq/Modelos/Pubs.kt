package com.example.mostrarrevistauteq.Modelos

data class Pubs(
    val section: String,
    val publication_id: String,
    val title: String,
    val doi: String,
    val `abstract`: String,
    val date_published: String,
    val submission_id: String,
    val section_id: String,
    val seq: String,
    val galeys: List<Galley>,
    val keywords: List<String>,
    val authors: List<Author>
)

data class Galley(
    val galley_id: String,
    val label: String,
    val file_id: String,
    val UrlViewGalley: String
)

data class Author(
    val nombres: String,
    val filiacion: String,
    val email: String
)
