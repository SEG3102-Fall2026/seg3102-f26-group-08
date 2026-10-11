package seg3102.hikingapp

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class HikingApplication

fun main(args: Array<String>) {
    runApplication<HikingApplication>(*args)
}
