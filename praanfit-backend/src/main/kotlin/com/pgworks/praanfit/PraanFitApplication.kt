package com.pgworks.praanfit

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class PraanFitApplication

fun main(args: Array<String>) {
    val logger = LoggerFactory.getLogger(PraanFitApplication::class.java)
    logger.info("Starting PraanFit Backend...")
    runApplication<PraanFitApplication>(*args)
}
