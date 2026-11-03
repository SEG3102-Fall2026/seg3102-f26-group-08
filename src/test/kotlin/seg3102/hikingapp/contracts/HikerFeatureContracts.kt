package seg3102.hikingapp.contracts

import io.cucumber.junit.platform.engine.Constants
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

@Suite
@SelectClasspathResource("seg3102/hikingapp/contracts/register_hiker.feature")
@SelectClasspathResource("seg3102/hikingapp/contracts/update_hiker_personal_information.feature")
@ConfigurationParameter(key = Constants.GLUE_PROPERTY_NAME, value = "seg3102.hikingapp.contracts")
class HikerFeatureContracts
