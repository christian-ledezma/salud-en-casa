package bo.saludencasa.navigation

import kotlinx.serialization.Serializable

@Serializable
data class StartupRoute(
    val playIntro: Boolean = true,
)

@Serializable
data object WelcomeRoute

@Serializable
data object RoleSelectionRoute

@Serializable
data object ProfileRoute

// The home screen with its navigation bar (docs/decisions.md, 2026-10-30, HT-25).
@Serializable
data object HomeRoute

@Serializable
data class PublicProfileRoute(
    val professionalId: String,
)

@Serializable
data class ScheduleAppointmentRoute(
    val professionalId: String,
    val serviceTypeId: String? = null,
)

@Serializable
data object ProfessionalSearchRoute

@Serializable
data object ImmediateCareRoute

@Serializable
data class MyRequestsRoute(
    val justCreated: Boolean = false,
)

@Serializable
data object InboxRoute

// The one screen of a negotiation, for either side: the professional's first
// offer and the thread that follows it (docs/decisions.md, 2026-10-27, HU-18 and
// HT-24). A null professionalId means the caller is the professional of it.
@Serializable
data class OfferThreadRoute(
    val requestId: String,
    val professionalId: String? = null,
)

// HU-19: the sealed agreement of a request, reached once an offer is accepted.
@Serializable
data class AttentionRoute(
    val requestId: String,
)

// HU-29: the rating of an attention, opened from it with the star the patient tapped
// already chosen (0 when none was).
@Serializable
data class RateAttentionRoute(
    val requestId: String,
    val rating: Int = 0,
)

// HU-21: the conversation of an attention, opened from it.
@Serializable
data class ConversationRoute(
    val requestId: String,
)

@Serializable
data object AvailabilityRoute

@Serializable
data object MyServicesRoute

@Serializable
data object AddressListRoute

@Serializable
data class AddressRoute(
    val addressId: String? = null,
)

@Serializable
data object VerificationRoute

@Serializable
data object DocumentReviewQueueRoute

@Serializable
data class DocumentReviewRoute(
    val profileId: String,
)

// HU-28: the administrator's disputes, oldest first, and one of them.
@Serializable
data object DisputeQueueRoute

@Serializable
data class DisputeReviewRoute(
    val paymentId: String,
)

// HU-33: the administrator's registry of requests and attentions, and one of its records.
@Serializable
data object RegistryRoute

// A boolean and not RegistryView: an enum in a route needs @Keep, which the domain cannot carry.
@Serializable
data class RegistryRecordRoute(
    val requestId: String,
    val attention: Boolean,
)

// HU-38: the professional's own subscription.
@Serializable
data object SubscriptionRoute
