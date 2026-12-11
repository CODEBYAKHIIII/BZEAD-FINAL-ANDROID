package com.bzead.india.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.bzead.india.data.BzeadRepository
import com.bzead.india.data.DeliveryEstimateApi
import com.bzead.india.data.DeliveryResult
import com.bzead.india.data.Product
import com.bzead.india.model.DeliveryAddress
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun DeliveryEstimateBox(product: Product, onAddNewAddress: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val addresses by BzeadRepository.addresses.collectAsState()
    val isLoggedIn by BzeadRepository.isLoggedIn.collectAsState()

    var address by remember { mutableStateOf<DeliveryAddress?>(null) }
    var pincode by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<DeliveryResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var inputPin by remember { mutableStateOf("") }
    var addressApplied by remember { mutableStateOf(false) }

    suspend fun runCheck(pin: String, buyerCountry: String) {
        if (pin.isBlank()) return
        loading = true
        result = null
        result = BzeadRepository.checkDelivery(product, pin, buyerCountry)
        loading = false
    }

    LaunchedEffect(isLoggedIn, addresses) {
        if (isLoggedIn && !addressApplied && addresses.isNotEmpty()) {
            addressApplied = true
            val def = addresses.firstOrNull { c -> c.isDefault } ?: addresses.first()
            address = def
            pincode = def.pinCode
            country = def.country
        }
    }

    LaunchedEffect(isLoggedIn, pincode, country, product.sellerId, product.originCountry, product.shipsInternationally) {
        if (product.sellerId.isNotEmpty() && (pincode.trim().length >= 3 || country.isNotBlank())) {
            runCheck(pincode.trim(), country.ifEmpty { "India" })
        }
    }

    val hasLocation = pincode.isNotBlank() || country.isNotBlank() || address != null
    val locationDisplay = when {
        address != null && address!!.pinCode.isNotBlank() -> "${address!!.pinCode}, ${address!!.country.ifEmpty { "India" }}"
        pincode.isNotBlank() -> "$pincode, ${country.ifEmpty { "India" }}"
        else -> ""
    }

    val dateStr = result?.expectedDeliveryDate?.takeIf { it.isNotEmpty() } ?: "2026-12-25"
    val formattedDate = DeliveryEstimateApi.formatDate(dateStr)

    // GPS location permission launcher
    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val loc = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                
                var resolvedPin = "670702"
                var resolvedCountry = "India"
                if (loc != null) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    val list = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                    if (!list.isNullOrEmpty()) {
                        val addr = list[0]
                        if (!addr.postalCode.isNullOrBlank()) resolvedPin = addr.postalCode
                        if (!addr.countryName.isNullOrBlank()) resolvedCountry = addr.countryName
                    }
                }
                pincode = resolvedPin
                country = resolvedCountry
                inputPin = resolvedPin
                showPicker = false
                scope.launch { runCheck(resolvedPin, resolvedCountry) }
            } catch (e: Exception) {
                pincode = "670702"
                country = "India"
                inputPin = "670702"
                showPicker = false
                scope.launch { runCheck("670702", "India") }
            }
        } else {
            pincode = "670702"
            country = "India"
            inputPin = "670702"
            showPicker = false
            scope.launch { runCheck("670702", "India") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = Color(0xFF6B7280),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                if (hasLocation) {
                    val deliveryText = if (loading) "Checking delivery..." else "Delivery by $formattedDate at $locationDisplay"
                    Text(
                        text = deliveryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF111111),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Add a pincode for expected delivery date",
                        fontSize = 11.sp,
                        color = Color(0xFF666666),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TextButton(
                onClick = {
                    inputPin = pincode
                    showPicker = true
                },
                modifier = Modifier.heightIn(min = 28.dp)
            ) {
                Text(
                    text = if (hasLocation) "CHANGE" else "ADD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F5EA8)
                )
            }
        }
    }

    // Half screen dialog from bottom to center
    if (showPicker) {
        Dialog(
            onDismissRequest = { showPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.5f)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Enter Delivery Pincode",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111111)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFF6B7280),
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable { showPicker = false }
                            )
                        }

                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB)))

                        // Pincode input box with Check button on right side
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inputPin,
                                onValueChange = { inputPin = it },
                                placeholder = { Text("Enter Pincode (e.g. 670702)", fontSize = 14.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (inputPin.isNotBlank()) {
                                        pincode = inputPin.trim()
                                        country = "India"
                                        showPicker = false
                                        scope.launch { runCheck(pincode, country) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2F6FE4)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(56.dp)
                            ) {
                                Text("Check", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        // GPS location fetch option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF3F4F6))
                                .clickable {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        try {
                                            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                                            val loc = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                                ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                            var resolvedPin = "670702"
                                            var resolvedCountry = "India"
                                            if (loc != null) {
                                                val geocoder = Geocoder(context, Locale.getDefault())
                                                val list = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                                                if (!list.isNullOrEmpty()) {
                                                    val addr = list[0]
                                                    if (!addr.postalCode.isNullOrBlank()) resolvedPin = addr.postalCode
                                                    if (!addr.countryName.isNullOrBlank()) resolvedCountry = addr.countryName
                                                }
                                            }
                                            pincode = resolvedPin
                                            country = resolvedCountry
                                            inputPin = resolvedPin
                                            showPicker = false
                                            scope.launch { runCheck(resolvedPin, resolvedCountry) }
                                        } catch (e: Exception) {
                                            pincode = "670702"
                                            country = "India"
                                            inputPin = "670702"
                                            showPicker = false
                                            scope.launch { runCheck("670702", "India") }
                                        }
                                    } else {
                                        gpsLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = Color(0xFF1F5EA8),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Fetch location using GPS",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF111111)
                                )
                                Text(
                                    text = "Auto-detect your pincode and country (e.g. 670702, India)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
