package com.bzead.india.data

import android.net.Uri

/**
 * Builds the public, read-only URL for a product-type icon.
 * R2 stores the current icon library as flat files:
 * bzeadicons1/{product-type}.webp
 */
object ProductTypeIconUrl {
    private const val BASE_URL = "https://bzead-product-icons.noreply-soulmateapp.workers.dev/icons"

    fun build(mainCategory: String, subCategory: String, productType: String): String? {
        val type = productType.trim()
        if (type.isEmpty()) return null

        // Category/subcategory are not part of the current R2 object keys.
        return "$BASE_URL/${Uri.encode(type)}.webp?v=4"
    }
}
