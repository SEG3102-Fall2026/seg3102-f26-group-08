package seg3102.hikingapp.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.hikingapp.application.usecases.GenerateTrailUsageReport
import seg3102.hikingapp.application.usecases.implementation.GenerateTrailUsageReportApplication
import seg3102.hikingapp.domain.Reporting.*
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository

@Configuration(proxyBeanMethods = false)
class ReportingConfiguration {
    @Bean fun reportingFacade(source: TrailUsageDataSource) = ReportingFacade(TrailUsageReportService(source))
    @Bean fun generateTrailUsageReport(reporting: ReportingFacade, trails: TrailRepository): GenerateTrailUsageReport =
        GenerateTrailUsageReportApplication(reporting, trails)
}
