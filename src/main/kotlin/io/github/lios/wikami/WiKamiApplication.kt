package io.github.lios.wikami

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class WiKamiApplication

fun main(args: Array<String>) {
    runApplication<WiKamiApplication>(*args)
}
