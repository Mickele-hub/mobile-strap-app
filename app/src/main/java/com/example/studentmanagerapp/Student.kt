package com.example.studentmanagerapp

import com.google.gson.annotations.SerializedName

// Modèle pour Strapi - champs exacts de la réponse
data class Student(
    val id: Int? = null, // Nullable pour la création
    val documentId: String? = null, // Nullable pour la création
    @SerializedName("numEt") val number: Int,
    val nom: String,
    @SerializedName("note_math") val noteMath: Float,
    @SerializedName("note_phys") val notePhys: Float,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val publishedAt: String? = null
) {
    val moyenne: Float
        get() = (noteMath + notePhys) / 2f
        
    val status: String
        get() = when {
            moyenne >= 10f -> "ADMIS"
            moyenne >= 5f -> "REDOUBLANT"
            else -> "EXCLUS"
        }
}

// Strapi Wrappers - structure correcte
data class StrapiResponse<T>(
    val data: T,
    val meta: Meta? = null
)

data class StrapiRequest<T>(
    val data: T
)

data class Meta(
    val pagination: Pagination? = null
)

data class Pagination(
    val page: Int,
    val pageSize: Int,
    val pageCount: Int,
    val total: Int
)