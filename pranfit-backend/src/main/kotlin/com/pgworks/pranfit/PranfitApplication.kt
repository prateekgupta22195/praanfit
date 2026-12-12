package com.pgworks.pranfit

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class PranfitApplication

fun main(args: Array<String>) {
    val logger = LoggerFactory.getLogger(PranfitApplication::class.java)
    logger.info("Starting PranFit Backend...")
    runApplication<PranfitApplication>(*args)
}
