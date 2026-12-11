package com.bzead.india.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import kotlinx.coroutines.launch
import com.bzead.india.data.BzeadRepository
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bzead.india.data.Product

@Composable
fun WebProductCard(
    product: Product,
    onProductClick: () -> Unit,
    onWishlistToggle: () -> Unit,
    isInWishlist: Boolean,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoggedIn by BzeadRepository.isLoggedIn.collectAsState()
    val cartItems by BzeadRepository.cartItems.collectAsState()
    val scope = rememberCoroutineScope()
    val flow = rememberAddToCartFlow(product, isLoggedIn, onNavigateToLogin) { onProductClick() }
    var quickViewOpen by remember { mutableStateOf(false) }
    var showFlyAnimation by remember { mutableStateOf(false) }

    val alreadyInCart = isLoggedIn && cartItems.any { it.product.id == product.id }
    val hasDiscount = product.originalPrice > product.price
    val pct = discountPct(product.price, product.originalPrice)
    val condition = conditionBadge(product.itemCondition)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onProductClick() }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color.White)
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Clean minimalist eye icon on top right (no white background card)
                IconButton(
                    onClick = { quickViewOpen = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RemoveRedEye,
                        contentDescription = "Quick view",
                        tint = Color(0xFF374151),
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (showFlyAnimation) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF16A34A),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Flying to Cart...", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(8.dp)) {
                // Brand name prominently on left side
                if (product.brand.isNotEmpty()) {
                    Text(
                        text = product.brand.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF004AAD),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Text(
                    text = product.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                    modifier = Modifier.heightIn(min = 24.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (product.rating > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(text = "${product.rating}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Bottom row: Selling price in red, MRP on bottom left, Blue Add Cart button on bottom right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatPrice(product.price),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFF0000)
                        )
                        if (hasDiscount) {
                            Text(
                                text = formatPrice(product.originalPrice),
                                fontSize = 10.sp,
                                color = Color(0xFF9CA3AF),
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                flow.handleAddToCart()
                                showFlyAnimation = true
                                kotlinx.coroutines.delay(800)
                                showFlyAnimation = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1976D2),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(0.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp).testTag("add_to_cart_${product.id}")
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (alreadyInCart) "Added" else "Add", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (quickViewOpen) {
        QuickViewDialog(
            product = product,
            flow = flow,
            isLoggedIn = isLoggedIn,
            isInWishlist = isInWishlist,
            onWishlistToggle = onWishlistToggle,
            onViewDetails = onProductClick,
            onClose = { quickViewOpen = false }
        )
    }
    flow.selectorProduct?.let { selected ->
        ProductVariantDialog(
            product = selected,
            fallbackPublicUnitPrice = product.price,
            onClose = { flow.closeSelector() },
            onAdded = { flow.onSelectorAdded() }
        )
    }
}

// Web ProductCard condition badge: used = blue-600, refurbished = green-600, brand_new/empty = none.
private fun conditionBadge(condition: String?): Pair<String, Color>? = when (condition) {
    "used_open_box" -> "Used - Open Box" to Color(0xFF2563EB)
    "used_like_new" -> "Used - Like New" to Color(0xFF2563EB)
    "used_very_good" -> "Used - Very Good" to Color(0xFF2563EB)
    "used_good" -> "Used - Good" to Color(0xFF2563EB)
    "used_acceptable" -> "Used - Acceptable" to Color(0xFF2563EB)
    "refurbished" -> "Refurbished" to Color(0xFF16A34A)
    else -> null
}
