package com.bzead.india.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bzead.india.data.CategoryItem

private const val IMAGE_BASE = "https://www.bzead.in/images/"

private val CATEGORY_IMAGES = mapOf(
    "Electronics" to "ELECTRONICS.png",
    "Fashion" to "FASHION.png",
    "Beauty & Health" to "BEAUTY_AND_PERSONAL_CARE.png",
    "Beauty & Personal Care" to "BEAUTY_AND_PERSONAL_CARE.png",
    "Home & Garden" to "HOME_AND_GARDEN.png",
    "Grocery" to "Grocery.png",
    "Grocery & Gourmet Food" to "GROCERY_AND_GOURMET_FOOD.png",
    "Grocery & Gourmet" to "GROCERY_AND_GOURMET_FOOD.png",
    "Health, Household & Baby Care" to "HEALTH_HOUSEHOLD_AND_BABY_CARE.png",
    "Health, Household & Baby" to "HEALTH_HOUSEHOLD_AND_BABY_CARE.png",
    "Sports & Outdoors" to "SPORTS_AND_OUTDOORS.png",
    "Sports, Fitness & Outdoors" to "SPORTS_AND_OUTDOORS.png",
    "Books" to "BOOKS.png",
    "Books & Media" to "BOOKS.png",
    "Toys, Games & Baby Products" to "TOYS_GAMES_AND_BABY_PRODUCTS.png",
    "Toys & Baby" to "TOYS_GAMES_AND_BABY_PRODUCTS.png",
    "Automotive & Industrial" to "AUTOMOTIVE_AND_INDUSTRIAL.png",
    "Automotive" to "AUTOMOTIVE_AND_INDUSTRIAL.png",
    "Jewellery & Luxury" to "JEWELLERY_AND_LUXURY.png",
    "Medical Equipment & Supplies" to "MEDICAL_EQUIPMENT_AND_SUPPLIES.png",
    "Safety & PPE" to "SAFETY_AND_PPE.png",
    "Software & Digital Products" to "SOFTWARE_AND_DIGITAL_PRODUCTS.png",
    "Industrial & Lab Supplies" to "INDUSTRIAL_AND_LAB_SUPPLIES.png",
    "Office Supplies & Stationery" to "OFFICE_SUPPLIES_AND_STATIONERY.png",
    "Gifts & Celebrations" to "GIFTS_AND_CELEBRATIONS.png",
    "Combo Offers" to "COMBO_OFFERS.png",
    "Home Appliances" to "HOME_APPLIANCES.png",
    "Musical Instruments" to "MUSICAL_INSTRUMENTS.png",
    "Garden & Outdoor Living" to "GARDEN_AND_OUTDOOR_LIVING.png",
    "Travel & Luggage" to "TRAVEL_AND_LUGGAGE.png"
)

/** Web `Categories`: compact circular category shortcuts with header background color. */
@Composable
fun CategoriesGrid3Col(
    categories: List<CategoryItem>,
    onCategoryClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B))
            .padding(vertical = 12.dp)
            .testTag("categories_grid_3col")
    ) {
        if (categories.isEmpty()) {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(5) {
                    Column(
                        modifier = Modifier.width(64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF334155))
                        )
                        Box(
                            modifier = Modifier
                                .height(10.dp)
                                .width(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF334155))
                        )
                    }
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categories.take(16)) { cat ->
                    CategoryCircle(cat) { onCategoryClick(cat.id) }
                }
            }
        }
    }
}

@Composable
private fun CategoryCircle(category: CategoryItem, onClick: () -> Unit) {
    val file = CATEGORY_IMAGES[category.name]
    var failed by remember(category.id) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(64.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color(0xFF334155), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (file != null && !failed) {
                AsyncImage(
                    model = IMAGE_BASE + file,
                    contentDescription = category.name,
                    contentScale = ContentScale.Crop,
                    onError = { failed = true },
                    modifier = Modifier.size(52.dp)
                )
            } else {
                Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(22.dp))
            }
        }
        Text(
            text = category.name,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp).width(64.dp)
        )
    }
}
