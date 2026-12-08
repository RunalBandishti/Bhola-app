package com.ola.companion.data.api

import com.ola.companion.data.model.ChargerPlaces
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Places / charger search. Served from the maps host, which differs from the data
 * backend: the data host 404s these routes.
 */
interface MapsApi {

    @GET("places/v1/maps/api/place/get_by_layers/json/")
    suspend fun nearbyChargers(
        @Query("location") location: String,
        @Query("radius") radius: Int,
        @Query("layers") layers: String = "HYPERCHARGER",
        @Query("strictbounds") strictBounds: Boolean = true,
        @Query("limit") limit: Int = 20,
    ): Response<ChargerPlaces>
}
