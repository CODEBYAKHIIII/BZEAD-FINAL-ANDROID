package com.bzead.india.data

import android.net.Uri

/**
 * Builds the public URL for a product-type icon.
 * The Worker maps verified Supabase product type names to their actual R2 filenames.
 */
object ProductTypeIconUrl {
    private const val BASE_URL = "https://bzead-product-icons.noreply-soulmateapp.workers.dev/icons"

    fun build(mainCategory: String, subCategory: String, productType: String): String? {
        val type = productType.trim()
        if (type.isEmpty()) return null

        // Encode the full product-type name as one path segment, including slashes.
        return "$BASE_URL/${Uri.encode(type)}.webp?v=5"
    }
}
