package com.example.studentmanagerapp

import retrofit2.http.*

interface ApiService {
    @GET("mobs")
    suspend fun getStudents(): StrapiResponse<List<Student>>  // Simplifié sans paramètres

    @POST("mobs")
    suspend fun addStudent(@Body request: StrapiRequest<Student>): StrapiResponse<Student>

    @PUT("mobs/{documentId}")
    suspend fun updateStudent(
        @Path("documentId") documentId: String,
        @Body request: StrapiRequest<Student>
    ): StrapiResponse<Student>

    @DELETE("mobs/{documentId}")
    suspend fun deleteStudent(@Path("documentId") documentId: String)
}