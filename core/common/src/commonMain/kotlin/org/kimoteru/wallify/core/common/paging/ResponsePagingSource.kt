package org.kimoteru.wallify.core.common.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseException

const val FIRST_PAGE = 1

/** The most the backend gives in one request, so the hourly limit is spent slowly. */
const val DEFAULT_PAGE_SIZE = 30

/**
 * A page shorter than the requested size is the last one. Use [createPager], which sets `initialLoadSize = pageSize`:
 * the page arithmetic is correct only when every request has the same size.
 */
class ResponsePagingSource<T : Any>(
    private val loader: suspend (page: Int, loadSize: Int) -> Response<List<T>>
) : PagingSource<Int, T>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val page = params.key ?: FIRST_PAGE
        val loadSize = params.loadSize

        return try {
            when (val response = loader(page, loadSize)) {
                is Response.Success -> LoadResult.Page(
                    data = response.data,
                    prevKey = if (page == FIRST_PAGE) null else page - 1,
                    nextKey = if (response.data.size < loadSize) null else page + 1
                )

                is Response.Error -> LoadResult.Error(ResponseException(response.errorData))
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            LoadResult.Error(exception)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, T>): Int? = state.getRefreshKeyOrNull()
}