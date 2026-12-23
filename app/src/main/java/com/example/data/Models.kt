package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "bhuwanhero3@gmail.com"
const val DEFAULT_WHATSAPP_NUMBER = "9763804979"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TournamentMode(val label: String) {
    FULL_MAP("Full Map"),
    CLASH_SQUAD("Clash Squad"),
    LONE_WOLF("Lone Wolf");

    companion object {
        fun fromRaw(raw: String): TournamentMode =
            entries.firstOrNull { it.name == raw } ?: FULL_MAP
    }
}

enum class TeamType(val label: String) {
    SOLO("Solo"),
    DUO("Duo"),
    SQUAD("Squad");

    companion object {
        fun fromRaw(raw: String): TeamType =
            entries.firstOrNull { it.name == raw } ?: SOLO
    }
}

enum class TournamentStatus(val label: String) {
    OPEN("Open"),
    LIVE("Live"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class TxType(val label: String) {
    DEPOSIT("eSewa Deposit"),
    WITHDRAW("eSewa Withdraw"),
    ENTRY_FEE("Match Entry"),
    PRIZE("Match Prize"),
    ADMIN_CREDIT("Admin Credit"),
    ADMIN_DEBIT("Admin Debit"),
    REFUND("Room Refund");

    companion object {
        fun fromRaw(raw: String): TxType =
            entries.firstOrNull { it.name == raw } ?: DEPOSIT
    }
}

enum class TxStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): TxStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class EsewaEnv(val label: String) {
    MANUAL_QR("eSewa Manual / Ref Verify"),
    SANDBOX("eSewa Sandbox (EPAYTEST)"),
    LIVE("eSewa Live Gateway");

    companion object {
        fun fromRaw(raw: String): EsewaEnv =
            entries.firstOrNull { it.name == raw } ?: MANUAL_QR
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val freeFireName: String = "",
    val freeFireUid: String = "",
    val esewaId: String = "",
    val depositBalance: Long = 0L,
    val winningBalance: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val banned: Boolean = false,
    val lastActionTournamentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalBalance: Long get() = depositBalance + winningBalance
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = TournamentMode.FULL_MAP.name,
    val mapName: String = "Bermuda",
    val teamType: String = TeamType.SOLO.name,
    val entryFee: Long = 0L,
    val prizePool: Long = 0L,
    val perKillPrize: Long = 0L,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val status: String = TournamentStatus.OPEN.name,
    val matchTimeLabel: String = "",
    val matchTimeMillis: Long = 0L,
    val rulesText: String = "",
    val roomReleased: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = TournamentMode.fromRaw(mode)
    val teamTypeEnum: TeamType get() = TeamType.fromRaw(teamType)
    val statusEnum: TournamentStatus get() = TournamentStatus.fromRaw(status)
    val isFull: Boolean get() = filledSlots >= maxSlots
}

@Keep
@IgnoreExtraProperties
data class RoomSecret(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Participant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val freeFireName: String = "",
    val freeFireUid: String = "",
    val slotNumber: Long = 1L,
    val entryFeePaid: Long = 0L,
    val kills: Long = 0L,
    val placement: Long = 0L,
    val prizeWon: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinedMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = TournamentMode.FULL_MAP.name,
    val mapName: String = "",
    val matchTimeLabel: String = "",
    val entryFeePaid: Long = 0L,
    val freeFireName: String = "",
    val freeFireUid: String = "",
    val slotNumber: Long = 1L,
    val kills: Long = 0L,
    val prizeWon: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = TournamentMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val type: String = TxType.DEPOSIT.name,
    val status: String = TxStatus.PENDING.name,
    val amount: Long = 0L,
    val esewaId: String = "",
    val referenceCode: String = "",
    val tournamentId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: TxType get() = TxType.fromRaw(type)
    val statusEnum: TxStatus get() = TxStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val supportWhatsapp: String = DEFAULT_WHATSAPP_NUMBER,
    val supportEmail: String = BOOTSTRAPPED_ADMIN_EMAIL,
    val supportHours: String = "7:00 AM - 11:00 PM NPT",
    val esewaMerchantNumber: String = DEFAULT_WHATSAPP_NUMBER,
    val esewaMerchantName: String = "Fire Arena NP",
    val esewaMerchantCode: String = "EPAYTEST",
    val esewaEnvironment: String = EsewaEnv.MANUAL_QR.name,
    val esewaQrBase64: String = "",
    val globalGameRules: String = "• No hacks, scripts, aimbots, or teaming.\n• Join the Custom Room 10 minutes before start time.\n• Enter your exact Free Fire IGN & UID when joining.\n• Keep match scoreboard screenshot for verification.\n• Entry fee is non-refundable once the room starts.",
    val minDeposit: Long = 50L,
    val minWithdraw: Long = 100L,
    val announcementBanner: String = "Daily Full Map & Clash Squad Customs live. Instant eSewa payouts!",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val esewaEnvEnum: EsewaEnv get() = EsewaEnv.fromRaw(esewaEnvironment)
}
