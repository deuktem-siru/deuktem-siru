package com.example.deuktemsiru_seller.domain.product

import com.deuktemsiru.core.CommerceCore

fun discountPrice(originalPrice: Int, rate: Int): Int = CommerceCore.discountPrice(originalPrice, rate)
