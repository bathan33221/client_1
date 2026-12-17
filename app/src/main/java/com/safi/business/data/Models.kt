package com.safi.business.data

import com.google.gson.annotations.SerializedName

// ==========================================
// OTA UPDATE MODELS
// ==========================================

data class AppVersionResponse(
    @SerializedName("version_code") val versionCode: Int,
    @SerializedName("version_name") val versionName: String,
    @SerializedName("release_date") val releaseDate: String = "",
    @SerializedName("apk_url") val apkUrl: String,
    @SerializedName("release_notes") val releaseNotes: String = "",
    @SerializedName("new_features") val newFeatures: String = "",
    @SerializedName("improvements") val improvements: String = "",
    @SerializedName("bug_fixes") val bugFixes: String = "",
    @SerializedName("force_update") val forceUpdate: Boolean = false,
    @SerializedName("file_size") val fileSize: Long = 0L,
    @SerializedName("sha256_checksum") val sha256Checksum: String = ""
) {
    val latestVersion: String get() = versionName
    val apkDownloadUrl: String get() = apkUrl
    val mandatoryUpdate: Boolean get() = forceUpdate
}

data class PublishUpdateRequest(
    @SerializedName("version_code") val versionCode: Int,
    @SerializedName("version_name") val versionName: String,
    @SerializedName("release_date") val releaseDate: String,
    @SerializedName("apk_url") val apkUrl: String,
    @SerializedName("release_notes") val releaseNotes: String,
    @SerializedName("new_features") val newFeatures: String,
    @SerializedName("improvements") val improvements: String,
    @SerializedName("bug_fixes") val bugFixes: String,
    @SerializedName("force_update") val forceUpdate: Boolean,
    @SerializedName("file_size") val fileSize: Long = 0L,
    @SerializedName("sha256_checksum") val sha256Checksum: String = ""
)

data class UploadApkResponse(
    val status: String,
    val filename: String,
    @SerializedName("apk_url") val apkUrl: String,
    @SerializedName("file_size") val fileSize: Long = 0L,
    @SerializedName("sha256_checksum") val sha256Checksum: String = ""
)

// ==========================================
// LIVE OTP MODELS
// ==========================================

data class OtpMessageDto(
    val id: Int,
    @SerializedName("phone_number") val phoneNumber: String,
    val sender: String = "SMS",
    @SerializedName("otp_code") val otpCode: String = "",
    @SerializedName("message_text") val messageText: String = "",
    @SerializedName("received_at") val receivedAt: String = ""
)

data class OtpListResponse(
    val otps: List<OtpMessageDto>
)

// ==========================================
// AUTH & USER MODELS
// ==========================================

data class RegisterRequest(
    @SerializedName("full_name") val fullName: String,
    val username: String,
    val password: String
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class UserDto(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("full_name") val fullName: String,
    val username: String,
    val approved: Boolean,
    val suspended: Boolean,
    @SerializedName("is_admin") val isAdmin: Boolean,
    @SerializedName("panel_username") val panelUsername: String?
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class MeResponse(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("is_admin") val isAdmin: Boolean,
    val approved: Boolean,
    val suspended: Boolean,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("app_username") val appUsername: String,
    @SerializedName("panel_username") val panelUsername: String?,
    @SerializedName("active_assigned_count") val activeAssignedCount: Int,
    @SerializedName("daily_limit_per_range") val dailyLimitPerRange: Int
)

data class LinkPanelRequest(
    @SerializedName("panel_username") val panelUsername: String
)

data class LinkPanelResponse(
    val status: String,
    @SerializedName("panel_username") val panelUsername: String?
)

// ==========================================
// RANGES, ALLOCATIONS & CATALOG MODELS
// ==========================================

data class RangeDto(
    val id: Int,
    val name: String,
    val prefix: String,
    val available: Int,
    @SerializedName("used_24h") val used24h: Int,
    @SerializedName("limit_24h") val limit24h: Int
)

data class RangesResponse(
    val ranges: List<RangeDto>
)

data class RangeQuotaInfo(
    val id: Int,
    val name: String,
    val prefix: String,
    @SerializedName("used_24h") val used24h: Int,
    @SerializedName("remaining_quota") val remainingQuota: Int,
    @SerializedName("limit_24h") val limit24h: Int
)

data class PrefixDto(
    @SerializedName("sub_prefix") val subPrefix: String,
    val available: Int,
    @SerializedName("max_order") val maxOrder: Int
)

data class PrefixesResponse(
    val range: RangeQuotaInfo,
    val prefixes: List<PrefixDto>
)

data class AssignRequest(
    @SerializedName("range_id") val rangeId: Int,
    @SerializedName("sub_prefix") val subPrefix: String,
    val quantity: Int
)

data class AssignResponse(
    @SerializedName("allocation_id") val allocationId: Int?,
    @SerializedName("panel_username") val panelUsername: String,
    @SerializedName("range_name") val rangeName: String,
    val prefix: String,
    val numbers: List<String>
)

data class UnassignRequest(
    @SerializedName("allocation_id") val allocationId: Int
)

data class DeleteAllocationsRequest(
    @SerializedName("allocation_ids") val allocationIds: List<Int> = emptyList(),
    @SerializedName("delete_all") val deleteAll: Boolean = false
)

data class DeleteAllocationsResponse(
    val status: String,
    @SerializedName("deleted_count") val deletedCount: Int
)

data class AllocationDto(
    val id: Int,
    @SerializedName("range_name") val rangeName: String,
    @SerializedName("range_prefix") val rangePrefix: String,
    @SerializedName("panel_username") val panelUsername: String,
    val quantity: Int,
    val numbers: List<String>,
    val status: String,
    @SerializedName("created_at") val createdAt: String
)

data class AllocationsResponse(
    val allocations: List<AllocationDto>
)

data class InventoryItemDto(
    val id: Int,
    val name: String,
    val quantity: Int,
    val price: Double
)

data class InventoryResponse(
    val items: List<InventoryItemDto>
)

// ==========================================
// ADMIN DASHBOARD MODELS
// ==========================================

data class AdminOverviewResponse(
    @SerializedName("pending_clients") val pendingClients: Int,
    @SerializedName("approved_clients") val approvedClients: Int,
    @SerializedName("suspended_clients") val suspendedClients: Int,
    @SerializedName("pending_panel_links") val pendingPanelLinks: Int,
    @SerializedName("unassigned_numbers") val unassignedNumbers: Int,
    @SerializedName("assigned_numbers") val assignedNumbers: Int,
    @SerializedName("payout_term") val payoutTerm: String = "7/1",
    @SerializedName("payout_rate") val payoutRate: String = "0"
)

data class AdminSyncResponse(
    @SerializedName("active_ranges") val activeRanges: Int,
    @SerializedName("numbers_cached") val numbersCached: Int
)

data class AdminClientDto(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("first_name") val firstName: String,
    val username: String,
    val approved: Boolean,
    val suspended: Boolean,
    @SerializedName("panel_username") val panelUsername: String?,
    @SerializedName("auth_source") val authSource: String,
    @SerializedName("daily_range_limit") val dailyRangeLimit: Int,
    @SerializedName("is_custom_limit") val isCustomLimit: Boolean,
    @SerializedName("active_numbers_count") val activeNumbersCount: Int
)

data class AdminClientsResponse(
    val clients: List<AdminClientDto>
)

data class AdminDecisionRequest(
    @SerializedName("user_id") val userId: Long,
    val action: String
)

data class AdminSetLimitRequest(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("daily_limit") val dailyLimit: Int
)

data class AdminDeleteUsersRequest(
    @SerializedName("user_ids") val userIds: List<Long> = emptyList(),
    @SerializedName("delete_all_suspended") val deleteAllSuspended: Boolean = false
)

data class AdminAddInventoryRequest(
    val name: String,
    val quantity: Int,
    val price: Double
)

data class PanelLinkRequestDto(
    val id: Int,
    @SerializedName("requester_user_id") val requesterUserId: Long,
    @SerializedName("requester_name") val requesterName: String,
    @SerializedName("requester_username") val requesterUsername: String,
    @SerializedName("requester_source") val requesterSource: String,
    @SerializedName("requested_panel_username") val requestedPanelUsername: String,
    @SerializedName("existing_owner_label") val existingOwnerLabel: String
)

data class PanelLinkRequestsResponse(
    val requests: List<PanelLinkRequestDto>
)

data class AdminPanelLinkDecisionRequest(
    @SerializedName("request_id") val requestId: Int,
    val action: String
)

data class ActiveRangeSummaryDto(
    @SerializedName("range_id") val rangeId: Int,
    @SerializedName("range_name") val rangeName: String,
    val prefix: String,
    @SerializedName("active_count") val activeCount: Int
)

data class ActiveNumberItemDto(
    val number: String,
    @SerializedName("range_id") val rangeId: Int,
    @SerializedName("range_name") val rangeName: String
)

data class ActiveSummaryResponse(
    val ranges: List<ActiveRangeSummaryDto>,
    @SerializedName("active_numbers") val activeNumbers: List<ActiveNumberItemDto>
)

data class AdminFlexibleReturnNumbersRequest(
    @SerializedName("user_id") val userId: OptionalLong? = null,
    @SerializedName("range_id") val rangeId: Int? = null,
    val numbers: List<String> = emptyList(),
    @SerializedName("return_all") val returnAll: Boolean = false
)

typealias OptionalLong = Long

data class AdminReturnNumbersResponse(
    @SerializedName("returned_count") val returnedCount: Int
)
