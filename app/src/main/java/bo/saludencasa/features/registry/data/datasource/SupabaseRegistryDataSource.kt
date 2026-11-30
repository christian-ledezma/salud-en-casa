package bo.saludencasa.features.registry.data.datasource

import bo.saludencasa.features.registry.data.model.AttentionRecordDto
import bo.saludencasa.features.registry.data.model.RequestRecordDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.PostgrestRequestBuilder

// Both views filter with is_admin() (docs/decisions.md, 2026-11-29, HU-33): anyone else reads
// no row, whatever the client asks.
class SupabaseRegistryDataSource(
    private val supabase: SupabaseClient,
) {
    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun fetchRequests(
        status: String?,
        from: String?,
        to: String?,
        offset: Long,
        limit: Long,
    ): List<RequestRecordDto> =
        supabase
            .from(REQUESTS)
            .select {
                page(status, from, to, offset, limit)
            }.decodeList<RequestRecordDto>()

    suspend fun fetchAttentions(
        status: String?,
        from: String?,
        to: String?,
        offset: Long,
        limit: Long,
    ): List<AttentionRecordDto> =
        supabase
            .from(ATTENTIONS)
            .select {
                page(status, from, to, offset, limit)
            }.decodeList<AttentionRecordDto>()

    suspend fun fetchRequest(requestId: String): RequestRecordDto? =
        supabase
            .from(REQUESTS)
            .select { filter { eq("request_id", requestId) } }
            .decodeSingleOrNull<RequestRecordDto>()

    suspend fun fetchAttention(requestId: String): AttentionRecordDto? =
        supabase
            .from(ATTENTIONS)
            .select { filter { eq("request_id", requestId) } }
            .decodeSingleOrNull<AttentionRecordDto>()

    // RF-13.4: the most recent first. request_id breaks ties so two rows created at the same
    // instant cannot swap places between pages. The range is on the date the card shows.
    private fun PostgrestRequestBuilder.page(
        status: String?,
        from: String?,
        to: String?,
        offset: Long,
        limit: Long,
    ) {
        filter {
            status?.let { eq("status", it) }
            from?.let { gte("card_at", it) }
            to?.let { lt("card_at", it) }
        }
        order("created_at", Order.DESCENDING)
        order("request_id", Order.DESCENDING)
        range(offset, offset + limit - 1)
    }

    private companion object {
        const val REQUESTS = "admin_request_registry"
        const val ATTENTIONS = "admin_attention_registry"
    }
}
