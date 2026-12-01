@file:Suppress("unused")

package com.example.tickets.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface UsuariosApiService {

    // Roles
    @GET("api/roles")
    suspend fun getRoles(): List<RolDTO>

    @GET("api/roles/{id}")
    suspend fun getRol(@Path("id") id: Int): RolDTO

    @POST("api/roles")
    suspend fun crearRol(@Body rol: RolDTO): RolDTO

    @PUT("api/roles/{id}")
    suspend fun actualizarRol(@Path("id") id: Int, @Body rol: RolDTO): RolDTO

    @DELETE("api/roles/{id}")
    suspend fun eliminarRol(@Path("id") id: Int): Response<Unit>

    // Usuarios
    @GET("api/usuarios")
    suspend fun getUsuarios(): List<UsuarioDTO>

    @GET("api/usuarios/{id}")
    suspend fun getUsuario(@Path("id") id: Int): UsuarioDTO

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDTO): UsuarioDTO

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Int, @Body usuario: UsuarioDTO): UsuarioDTO

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Int): Response<Unit>
}
