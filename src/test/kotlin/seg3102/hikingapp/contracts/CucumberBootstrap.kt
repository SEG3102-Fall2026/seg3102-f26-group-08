package seg3102.hikingapp.contracts

import io.cucumber.spring.CucumberContextConfiguration
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.test.context.ContextConfiguration

// Existing Cucumber fixtures construct their domain objects with test stubs.
// Do not start PostgreSQL or the production HTTP/security/external-service adapters for them.
@CucumberContextConfiguration
@ContextConfiguration(classes = [ContractTestConfiguration::class])
class CucumberBootstrap

@TestConfiguration(proxyBeanMethods = false)
class ContractTestConfiguration
