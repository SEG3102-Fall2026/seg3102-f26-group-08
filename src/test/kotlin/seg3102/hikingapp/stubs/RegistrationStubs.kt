package seg3102.hikingapp.stubs

import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import java.time.ZonedDateTime
import java.util.UUID

/** Concrete factory stays in test sources; it owns identity, hashing and aggregate construction. */
class StubHikerFactory(private val passwords: PasswordService) : HikerFactory {
    override fun create(hikerInfo: RegisterHikerDto, now: ZonedDateTime): Hiker {
        val minor = hikerInfo.dateOfBirth.plusYears(18).isAfter(now.toLocalDate())
        val personal = PersonalInformation(hikerInfo.names, hikerInfo.phone, hikerInfo.homeAddress,
            hikerInfo.emergencyContactName, hikerInfo.emergencyContactPhone, hikerInfo.skillLevel,
            hikerInfo.dateOfBirth)
        val waiver = WaiverAcceptance(now, if (minor) hikerInfo.guardianName else null,
            if (minor) now else null, hikerInfo.waiverAccepted,
            if (minor) hikerInfo.guardianWaiverAccepted else null)
        return Hiker(UUID.randomUUID(), hikerInfo.email, hikerInfo.dateOfBirth, personal,
            passwords.hash(hikerInfo.password), waiver)
    }
}
