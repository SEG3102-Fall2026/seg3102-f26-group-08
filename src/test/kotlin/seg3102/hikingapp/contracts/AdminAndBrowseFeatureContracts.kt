package seg3102.hikingapp.contracts

import io.cucumber.junit.platform.engine.Constants
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

/**
 * Runs Update Membership Status, Record Leader Certification and Browse Hikes on their own:
 * ./gradlew adminAndBrowseContracts
 * (the full suite, CucumberContracts, also runs these three features.)
 */
@Suite
@SelectClasspathResource("seg3102/hikingapp/contracts/update_hiker_membership_status.feature")
@SelectClasspathResource("seg3102/hikingapp/contracts/update_hiker_certification.feature")
@SelectClasspathResource("seg3102/hikingapp/contracts/browse_hikes.feature")
@ConfigurationParameter(key = Constants.GLUE_PROPERTY_NAME, value = "seg3102.hikingapp.contracts")
class AdminAndBrowseFeatureContracts
