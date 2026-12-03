package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.*

interface GenerateTrailUsageReport {
    fun availableTrails(): List<TrailReportOptionDto>
    fun generate(query: GenerateTrailUsageReportDto): TrailUsageReportDto
}
