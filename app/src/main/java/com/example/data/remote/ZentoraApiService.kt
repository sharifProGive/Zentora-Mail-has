package com.example.data.remote

import com.example.data.model.AuthResponse
import com.example.data.model.BasicResponse
import com.example.data.model.CheckUsernameRequest
import com.example.data.model.CheckUsernameResponse
import com.example.data.model.LoginRequest
import com.example.data.model.MailListResponse
import com.example.data.model.MarkReadRequest
import com.example.data.model.ProfileResponse
import com.example.data.model.RegisterRequest
import com.example.data.model.SendMailRequest
import com.example.data.model.SendMailResponse
import com.example.data.model.UpdateProfileRequest
import com.example.data.model.VerifyLoginRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ZentoraApiService {

    @POST("api/auth/check-username")
    suspend fun checkUsername(@Body request: CheckUsernameRequest): Response<CheckUsernameResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/verify-login")
    suspend fun verifyLogin(@Body request: VerifyLoginRequest): Response<AuthResponse>

    @GET("api/user/profile")
    suspend fun getProfile(): Response<ProfileResponse>

    @POST("api/user/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ProfileResponse>

    @GET("api/mail/inbox")
    suspend fun getInbox(): Response<MailListResponse>

    @GET("api/mail/sent")
    suspend fun getSent(): Response<MailListResponse>

    @POST("api/mail/send")
    suspend fun sendMail(@Body request: SendMailRequest): Response<SendMailResponse>

    @POST("api/mail/read")
    suspend fun markRead(@Body request: MarkReadRequest): Response<BasicResponse>
}
