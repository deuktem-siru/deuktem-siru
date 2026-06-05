package com.deuktemsiru

import com.deuktemsiru.core.CommerceCore
import com.deuktemsiru.configuration.*

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class DeuktemsiruApplication

fun main(args: Array<String>) {
	check(CommerceCore.settlementFee(50) == 2)
	runApplication<DeuktemsiruApplication>(*args)
}
