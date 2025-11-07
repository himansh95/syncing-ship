package com.syncingship.app.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface StravaApiService {
    
    @FormUrlEncoded
    @POST("oauth/token")
    suspend fun exchangeToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("code") code: String,
        @Field("grant_type") grantType: String = "authorization_code"
    ): Response<StravaTokenResponse>
    
    @FormUrlEncoded
    @POST("oauth/token")
    suspend fun refreshToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("refresh_token") refreshToken: String,
        @Field("grant_type") grantType: String = "refresh_token"
    ): Response<StravaTokenResponse>
    
    @FormUrlEncoded
    @POST("oauth/deauthorize")
    suspend fun deauthorize(
        @Field("access_token") accessToken: String
    ): Response<DeauthorizeResponse>
    
    @Multipart
    @POST("api/v3/uploads")
    suspend fun uploadActivity(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part,
        @Part("data_type") dataType: RequestBody,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody?,
        @Part("activity_type") activityType: RequestBody?
    ): Response<StravaUploadResponse>
    
    @GET("api/v3/uploads/{id}")
    suspend fun getUploadStatus(
        @Header("Authorization") authorization: String,
        @Path("id") uploadId: Long
    ): Response<StravaUploadResponse>
    
    @FormUrlEncoded
    @PUT("api/v3/activities/{id}")
    suspend fun updateActivity(
        @Header("Authorization") authorization: String,
        @Path("id") activityId: Long,
        @Field("hide_from_home") hideFromHome: Boolean
    ): Response<StravaActivityResponse>
}

data class StravaTokenResponse(
    val access_token: String,
    val refresh_token: String,
    val expires_at: Long,
    val expires_in: Int,
    val athlete: StravaTokenAthlete?
)

data class StravaTokenAthlete(
    val id: Long
)

data class StravaUploadResponse(
    val id: Long,
    val id_str: String?,
    val external_id: String?,
    val error: String?,
    val status: String,
    val activity_id: Long?
)

data class StravaActivityResponse(
    val id: Long,
    val name: String?,
    val hide_from_home: Boolean?
)

data class DeauthorizeResponse(
    val access_token: String?
)
