package com.bzead.india.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bzead.india.data.BzeadRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ProfilePrimary = Color(0xFF1E293B)
private val ProfileAccent = Color(0xFFFBBF24)
private val ProfileInk = Color(0xFF0F172A)
private val ProfileMuted = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateToOrders: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToPolicy: (String) -> Unit,
    onNavigateToAddresses: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToContact: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    onNavigateToSignup: () -> Unit = {},
    onNavigateToHome: () -> Unit = onNavigateToLogin,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val isLoggedIn by BzeadRepository.isLoggedIn.collectAsState()
    val userName by BzeadRepository.userName.collectAsState()
    val userEmail by BzeadRepository.userEmail.collectAsState()
    val userPhone by BzeadRepository.userPhone.collectAsState()
    val userCountry by BzeadRepository.userCountry.collectAsState()
    val scope = rememberCoroutineScope()

    var showEditDialog by remember { mutableStateOf(false) }
    var editField by remember { mutableStateOf("") }
    var editValue by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var confirmLogout by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var deleteAcknowledged by remember { mutableStateOf(false) }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            BzeadRepository.loadUserCountry()
            BzeadRepository.refreshAddresses()
        }
    }

    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            delay(3000)
            successMessage = null
        }
    }

    fun openEdit(field: String) {
        editField = field
        editValue = when (field) {
            "name" -> userName.orEmpty()
            "phone" -> userPhone.orEmpty()
            else -> ""
        }
        errorMessage = null
        showEditDialog = true
    }

    fun saveEditedField() {
        isSaving = true
        errorMessage = null
        scope.launch {
            val err = BzeadRepository.saveProfileField(editField, editValue)
            isSaving = false
            if (err == null) {
                successMessage = "${editField.replaceFirstChar { it.uppercase() }} updated successfully!"
                showEditDialog = false
            } else {
                errorMessage = err
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Account", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ProfilePrimary,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF1F5F9)
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF1F5F9))
                .verticalScroll(rememberScrollState())
        ) {
            successMessage?.let {
                Box(modifier = Modifier.padding(16.dp)) {
                    ProfileMessageBanner(it, false) { successMessage = null }
                }
            }
            errorMessage?.let {
                Box(modifier = Modifier.padding(16.dp)) {
                    ProfileMessageBanner(it, true) { errorMessage = null }
                }
            }

            if (!isLoggedIn) {
                // Native Guest State Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEF3C7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(36.dp))
                            }
                            Text("Welcome to BZEAD", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ProfileInk)
                            Text("Sign in to manage your orders, wishlist, delivery addresses, and personal profile.", fontSize = 14.sp, color = ProfileMuted, textAlign = TextAlign.Center)

                            Button(
                                onClick = onNavigateToLogin,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ProfilePrimary)
                            ) {
                                Text("Log In to Account", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }

                            OutlinedButton(
                                onClick = onNavigateToSignup,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Create New Account", color = ProfilePrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            } else {
                // Native Profile Header Card with gradient/navy background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(ProfilePrimary, Color(0xFF334155))
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // User Avatar Initials
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ProfileAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            val initials = userName.orEmpty().split(" ")
                                .filter { it.isNotBlank() }
                                .take(2)
                                .joinToString("") { it.take(1).uppercase() }
                                .ifEmpty { "BZ" }
                            Text(initials, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = userName.orEmpty().ifEmpty { "Valued Customer" },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Default.Verified, contentDescription = null, tint = ProfileAccent, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = userEmail.orEmpty().ifEmpty { "No email linked" },
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!userPhone.isNullOrBlank()) {
                                Text(
                                    text = userPhone.orEmpty(),
                                    fontSize = 13.sp,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quick Hub Access Grid / Cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: Quick Access
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileQuickTab(icon = Icons.Default.ShoppingBag, label = "My Orders", onClick = onNavigateToOrders)
                            ProfileQuickTab(icon = Icons.Default.FavoriteBorder, label = "Wishlist", onClick = onNavigateToWishlist)
                            ProfileQuickTab(icon = Icons.Default.LocationOn, label = "Addresses", onClick = onNavigateToAddresses)
                            ProfileQuickTab(icon = Icons.Default.Notifications, label = "Alerts", onClick = onNavigateToNotifications)
                        }
                    }

                    // Section 2: Account & Security Settings
                    ProfileSectionCard(title = "Account & Personal Info") {
                        ProfileSettingRow(
                            icon = Icons.Default.Person,
                            title = "Full Name",
                            value = userName.orEmpty().ifEmpty { "Add your name" },
                            onClick = { openEdit("name") }
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Phone,
                            title = "Phone Number",
                            value = userPhone.orEmpty().ifEmpty { "Add phone number" },
                            onClick = { openEdit("phone") }
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Mail,
                            title = "Email Address",
                            value = userEmail.orEmpty().ifEmpty { "Not provided" },
                            subtitle = "Verified & secure",
                            onClick = {}
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Public,
                            title = "Country / Region",
                            value = userCountry.orEmpty().ifEmpty { "India" },
                            onClick = {}
                        )
                    }

                    // Section 3: Shopping & Preferences
                    ProfileSectionCard(title = "Shopping & Preferences") {
                        ProfileSettingRow(
                            icon = Icons.Default.LocationOn,
                            title = "Saved Delivery Addresses",
                            value = "Manage shipping locations",
                            onClick = onNavigateToAddresses
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Key,
                            title = "Change Password & Security",
                            value = "Update security credentials",
                            onClick = onNavigateToSettings
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Download,
                            title = "Download My Data",
                            value = "Export account archive",
                            onClick = onNavigateToContact
                        )
                    }

                    // Section 4: Support & Legal
                    ProfileSectionCard(title = "Support & About") {
                        ProfileSettingRow(
                            icon = Icons.Default.HelpOutline,
                            title = "Help & Contact Support",
                            value = "Get assistance",
                            onClick = onNavigateToContact
                        )
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                        ProfileSettingRow(
                            icon = Icons.Default.Info,
                            title = "About BZEAD",
                            value = "Version 1.0.0",
                            onClick = { onNavigateToPolicy("about") }
                        )
                    }

                    // Section 5: Session & Danger Zone
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { confirmLogout = true }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFEF2F2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Logout, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Log Out", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFDC2626))
                                    Text("Sign out of this device securely", fontSize = 12.sp, color = ProfileMuted)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        deleteAcknowledged = false
                                        confirmDeleteAccount = true
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFEF2F2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Delete Account", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB91C1C))
                                    Text("Permanently remove account and data", fontSize = 12.sp, color = ProfileMuted)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    // Native Edit Field Dialog
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit ${editField.replaceFirstChar { it.uppercase() }}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (editField == "phone") KeyboardType.Phone else KeyboardType.Text
                        ),
                        label = { Text("New ${editField}") }
                    )
                    errorMessage?.let {
                        Text(it, color = Color(0xFFDC2626), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = ::saveEditedField,
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = ProfilePrimary)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Save Changes", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Logout Confirmation Dialog
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Log Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out from your BZEAD account?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmLogout = false
                        scope.launch {
                            BzeadRepository.logout()
                            onNavigateToHome()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Log Out", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Account Confirmation Dialog
    if (confirmDeleteAccount) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false; deleteAcknowledged = false },
            title = { Text("Delete Account", color = Color(0xFFB91C1C), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("This will permanently remove your profile, order history access, saved addresses, and wishlist. This action cannot be undone.")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = deleteAcknowledged, onCheckedChange = { deleteAcknowledged = it })
                        Text("I understand this action is permanent.", fontSize = 13.sp, color = ProfileInk)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAccount = false
                        deleteAcknowledged = false
                        onNavigateToContact()
                    },
                    enabled = deleteAcknowledged,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Delete Account", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAccount = false; deleteAcknowledged = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileQuickTab(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFEFF6FF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(22.dp))
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ProfileInk)
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = ProfileMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ProfileSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F5F9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(18.dp))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ProfileInk)
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.sp, color = Color(0xFF16A34A))
            } else if (value.isNotBlank()) {
                Text(value, fontSize = 12.sp, color = ProfileMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ProfileMessageBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    val bg = if (isError) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
    val fg = if (isError) Color(0xFFB91C1C) else Color(0xFF166534)
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isError) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(message, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = fg, fontSize = 13.sp)
            }
        }
    }
}
