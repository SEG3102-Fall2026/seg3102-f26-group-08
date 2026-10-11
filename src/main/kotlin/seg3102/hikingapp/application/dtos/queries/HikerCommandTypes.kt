package seg3102.hikingapp.application.dtos.queries

data class AuthenticatedActor(val subject: String)

enum class SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED, EXPERT }

enum class MembershipStatus { ACTIVE, EXPIRED, SUSPENDED }
