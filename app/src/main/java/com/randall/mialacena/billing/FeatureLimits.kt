package com.randall.mialacena.billing

object FeatureLimits {
    const val FREE_MAX_PRODUCTS = 20
    const val FREE_MAX_FAMILY_MEMBERS = 1
    const val FREE_MAX_OCR_SCANS = 2

    fun canAddProduct(currentCount: Int, isPro: Boolean): Boolean =
        isPro || currentCount < FREE_MAX_PRODUCTS

    fun canAddFamilyMember(currentCount: Int, isPro: Boolean): Boolean =
        isPro || currentCount < FREE_MAX_FAMILY_MEMBERS

    fun canScanReceipt(usedScans: Int, isPro: Boolean): Boolean =
        isPro || usedScans < FREE_MAX_OCR_SCANS
}