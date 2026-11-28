
package com.example

import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.newTvSeriesSearchResponse
import com.lagradost.cloudstream3.toNewSearchResponseList
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson
import com.lagradost.cloudstream3.utils.StringUtils.encodeUri
import kotlinx.serialization.Serializable

class ExampleProvider : MainAPI() {

    override var mainUrl = "https://phim.nguonc.com"
    override var name = "NguonC"
    override var lang = "vi"

    override val supportedTypes = setOf(
        TvType.Movie,
        TvType.TvSeries
    )

    override val hasMainPage = true

    private val apiUrl = "$mainUrl/api"

    @Serializable
    data class ApiResponse(
        val status: String? = null,
        val items: List<MovieItem> = emptyList(),
        val paginate: Pagination? = null
    )

    @Serializable
    data class Pagination(
        val current_page: Int = 1,
        val total_page: Int = 1
    )

    @Serializable
    data class MovieItem(
        val name: String = "",
        val original_name: String? = null,
        val slug: String = "",
        val year: String? = null,
        val thumb_url: String? = null,
        val poster_url: String? = null,
        val quality: String? = null,
        val total_episodes: String? = null
    )

    private fun MovieItem.toSearch(): SearchResponse {
        val title = name.ifBlank { original_name ?: slug }
        val image = thumb_url ?: poster_url
        val yearNumber = year?.toIntOrNull()
        val isSeries = (total_episodes?.toIntOrNull() ?: 0) > 1

        return if (isSeries) {
            newTvSeriesSearchResponse(
                title,
                slug,
                TvType.TvSeries
            ) {
                posterUrl = image
                year = yearNumber
            }
        } else {
            newMovieSearchResponse(
                title,
                slug,
                TvType.Movie
            ) {
                posterUrl = image
                year = yearNumber
            }
        }
    }

    override suspend fun getMainPage(
        page: Int,
        request: MainPageRequest
    ): HomePageResponse {
        val response = app.get(
            "$apiUrl/films/phim-moi-cap-nhat?page=$page"
        ).text

        val data = tryParseJson<ApiResponse>(response)
            ?: return newHomePageResponse(
                HomePageList("Phim mới cập nhật", emptyList())
            )

        val movies = data.items.map { it.toSearch() }

        return newHomePageResponse(
            HomePageList("Phim mới cập nhật", movies),
            hasNext = (data.paginate?.current_page ?: page) <
                (data.paginate?.total_page ?: page)
        )
    }

    override suspend fun search(
        query: String,
        page: Int
    ): SearchResponseList? {
        val response = app.get(
            "$apiUrl/films/search?keyword=${query.encodeUri()}&page=$page"
        ).text

        val data = tryParseJson<ApiResponse>(response) ?: return null

        return data.items.map { it.toSearch() }
            .toNewSearchResponseList(
                hasNext = (data.paginate?.current_page ?: page) <
                    (data.paginate?.total_page ?: page)
            )
    }
}
