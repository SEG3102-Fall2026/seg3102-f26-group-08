package seg3102.hikingapp.infrastructure.registration

import org.springframework.stereotype.Component
import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFactory
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PasswordService
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import java.util.UUID
import java.time.ZonedDateTime

@Component
class SpringHikerFactory(
    private val passwords: PasswordService
) : HikerFactory {

    override fun create(
        hikerInfo: RegisterHikerDto,
        now: ZonedDateTime
    ): Hiker {
        val minor = hikerInfo.dateOfBirth.plusYears(18).isAfter(now.toLocalDate())

        val personal = PersonalInformation(
            hikerInfo.names,
            hikerInfo.phone,
            hikerInfo.homeAddress,
            hikerInfo.emergencyContactName,
            hikerInfo.emergencyContactPhone,
            hikerInfo.skillLevel,
            hikerInfo.dateOfBirth
        )

        val waiver = WaiverAcceptance(
            now,
            if (minor) hikerInfo.guardianName else null,
            if (minor) now else null,
            hikerInfo.waiverAccepted,
            if (minor) hikerInfo.guardianWaiverAccepted else null
        )

        return Hiker(
            UUID.randomUUID(),
            hikerInfo.email.trim().lowercase(),
            hikerInfo.dateOfBirth,
            personal,
            passwords.hash(hikerInfo.password),
            waiver
        )
    }
}
