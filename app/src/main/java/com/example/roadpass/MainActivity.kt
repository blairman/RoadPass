package com.example.roadpass

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp


import androidx.compose.material3.CircularProgressIndicator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.roadpass.data.OfflineRecordRepository
import com.example.roadpass.work.WorkManagerScheduler
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                RoadPassApp()
            }
        }
    }
}

// --------------------------------------
// MAIN APP AND HOME PAGE NAVIGATION
// --------------------------------------


@Composable


fun RoadPassApp() {
    var selectedScreen by remember { mutableStateOf("Home") }

    when (selectedScreen) {
        "Home" -> HomeScreen(
            onDriverClick = { selectedScreen = "Driver" },
            onOfficerClick = { selectedScreen = "OfficerLogin" }
        )

        "OfficerLogin" -> OfficerLoginScreen(
            onLoginSuccess = { selectedScreen = "OfficerDashboard" },
            onBackClick = { selectedScreen = "Home" }
        )

        "OfficerDashboard" -> OfficerDashboardScreen(
            onRecordClick = { selectedScreen = "LogSeizure" },
            onViewClick = { selectedScreen = "ViewInformation" },
            onLogoutClick = {
                FirebaseAuth.getInstance().signOut()
                selectedScreen = "Home"
            }
        )

        "LogSeizure" -> LogSeizureScreen(
            onBackToHome = { selectedScreen = "OfficerDashboard" }
        )

        "ViewInformation" -> ViewInformationScreen(
            onBackClick = { selectedScreen = "OfficerDashboard" }
        )

        "Driver" -> RoleScreen(
            role = "Driver",
            onBackClick = { selectedScreen = "Home" },
            onRegisterClick = { selectedScreen = "DriverRegistration" },
            onLoginClick = { selectedScreen = "DriverLogin" }
        )

        "DriverRegistration" -> DriverRegistrationScreen(
            onRegisterClick = { selectedScreen = "Driver" },
            onBackClick = { selectedScreen = "Driver" },
            onLoginClick = { selectedScreen = "DriverLogin" }
        )

        "DriverLogin" -> DriverLoginScreen(
            onLoginSuccess = { selectedScreen = "DriverDashboard" },
            onBackClick = { selectedScreen = "Driver" },
            onRegisterClick = { selectedScreen = "DriverRegistration" }
        )

        "DriverDashboard" -> DriverDashboardScreen(
            onProfileClick = { selectedScreen = "DriverProfile" },
            onStatusClick = { selectedScreen = "CheckStatus" },
            onLogoutClick = {
                FirebaseAuth.getInstance().signOut()
                selectedScreen = "Home"
            }
        )

        "DriverProfile" -> DriverProfileScreen(
            onBackClick = { selectedScreen = "DriverDashboard" }
        )

        "CheckStatus" -> CheckStatusScreen(
            onBackClick = { selectedScreen = "DriverDashboard" }
        )
    }
}



@Composable
fun OfficerDashboardScreen(
    onRecordClick: () -> Unit,
    onViewClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Text(
                text = "Officer Dashboard",
                modifier = Modifier.padding(20.dp),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Welcome, Officer",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "What would you like to do?",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onRecordClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text("Record Information")
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = onViewClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Text("View Information")
            }

            Spacer(modifier = Modifier.height(32.dp))

            TextButton(onClick = onLogoutClick) {
                Text("Log Out")
            }
        }
    }
}



@Composable
fun ViewInformationScreen(
    onBackClick: () -> Unit
) {
    var licenseNumber by remember { mutableStateOf("") }

    var records by remember {
        mutableStateOf<List<Pair<String, Map<String, Any?>>>>(emptyList())
    }

    var searchError by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showResultsPage by remember { mutableStateOf(false) }
    var updatingRecordId by remember { mutableStateOf<String?>(null) }
    var updateMessage by remember { mutableStateOf("") }

    val db = FirebaseFirestore.getInstance()

    // Search Firestore records
    fun searchRecords() {
        if (licenseNumber.isBlank()) {
            searchError = "Please enter a licence number."
            return
        }

        isLoading = true
        searchError = ""
        updateMessage = ""
        records = emptyList()

        db.collection("seizureRecords")
            .whereEqualTo("licenseNumber", licenseNumber.trim())
            .get()
            .addOnSuccessListener { result ->

                records = result.documents.map { document ->
                    document.id to (document.data ?: emptyMap())
                }

                isLoading = false

                if (records.isNotEmpty()) {
                    showResultsPage = true
                } else {
                    searchError =
                        "No seizure records found for this licence number."
                }
            }
            .addOnFailureListener { exception ->
                isLoading = false
                searchError =
                    "Unable to retrieve records: ${exception.message}"
            }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // TOP BAR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (showResultsPage) {
                            showResultsPage = false
                            updateMessage = ""
                        } else {
                            onBackClick()
                        }
                    }
                ) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.9f, size.height / 2),
                            end = Offset(size.width * 0.2f, size.height / 2),
                            strokeWidth = stroke
                        )

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.45f, size.height * 0.2f),
                            end = Offset(size.width * 0.2f, size.height / 2),
                            strokeWidth = stroke
                        )

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.2f, size.height / 2),
                            end = Offset(size.width * 0.45f, size.height * 0.8f),
                            strokeWidth = stroke
                        )
                    }
                }

                Text(
                    text = if (showResultsPage) {
                        "Search Results"
                    } else {
                        "View Information"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // SEARCH PAGE
        if (!showResultsPage) {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = "Search Seizure Records",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter the driver's licence number to look up records."
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = licenseNumber,
                    onValueChange = {
                        licenseNumber = it
                        searchError = ""
                        updateMessage = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Driver Licence Number") },
                    placeholder = { Text("Enter licence number") },
                    singleLine = true,
                    isError = searchError.isNotEmpty()
                )

                if (searchError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = searchError,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { searchRecords() },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Search Record")
                    }
                }
            }

        } else {

            // SEARCH RESULTS PAGE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {

                Text(
                    text = "Records for Licence Number: ${licenseNumber.trim()}",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${records.size} seizure record(s) found."
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (updateMessage.isNotEmpty()) {
                    Text(
                        text = updateMessage,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                records.forEachIndexed { index, recordPair ->

                    val recordId = recordPair.first
                    val record = recordPair.second

                    val status =
                        record["status"]?.toString() ?: "Not available"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = "Seizure Record ${index + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Driver Licence Number")
                            Text(
                                record["licenseNumber"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Document Type")
                            Text(
                                record["documentType"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Reason for Seizure")
                            Text(
                                record["reason"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Officer Identification Number")
                            Text(
                                record["officerID"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Officer Station")
                            Text(
                                record["station"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Date and Time")
                            Text(
                                record["dateTime"]?.toString()
                                    ?: "Not available"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text("Current Document Status")

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                color = when (status.uppercase()) {
                                    "HELD" -> Color(0xFFFFE0B2)
                                    "RELEASED" -> Color(0xFFC8E6C9)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = status,
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 6.dp
                                    ),
                                    color = Color.DarkGray
                                )
                            }

                            // RELEASE BUTTON
                            if (status.uppercase() == "HELD") {

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (updatingRecordId == null) {

                                            updatingRecordId = recordId
                                            updateMessage = ""

                                            db.collection("seizureRecords")
                                                .document(recordId)
                                                .update("status", "RELEASED")
                                                .addOnSuccessListener {

                                                    records = records.map { item ->
                                                        if (item.first == recordId) {
                                                            val updatedData =
                                                                item.second.toMutableMap()

                                                            updatedData["status"] =
                                                                "RELEASED"

                                                            recordId to updatedData
                                                        } else {
                                                            item
                                                        }
                                                    }

                                                    updatingRecordId = null

                                                    updateMessage =
                                                        "Document successfully marked as RELEASED."
                                                }
                                                .addOnFailureListener { exception ->

                                                    updatingRecordId = null

                                                    updateMessage =
                                                        "Unable to release document: ${exception.message}"
                                                }
                                        }
                                    },
                                    enabled = updatingRecordId == null,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF2E7D32)
                                    )
                                ) {
                                    if (updatingRecordId == recordId) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = Color.White
                                        )
                                    } else {
                                        Text("Mark as Released")
                                    }
                                }

                            } else if (status.uppercase() == "RELEASED") {

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "This document has already been released.",
                                    color = Color(0xFF2E7D32),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        showResultsPage = false
                        updateMessage = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Back to Search")
                }
            }
        }
    }
}



@Composable
fun DriverRegistrationScreen(
    onRegisterClick: () -> Unit,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    var firebaseError by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf("") }
    var licenseError by remember { mutableStateOf(false) }
    var phoneError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }
    var confirmError by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {

        // Blue top bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 8.dp,
                    vertical = 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.9f, size.height / 2),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )
                        drawLine(
                            Color.White,
                            Offset(size.width * 0.45f, size.height * 0.2f),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )
                        drawLine(
                            Color.White,
                            Offset(size.width * 0.2f, size.height / 2),
                            Offset(size.width * 0.45f, size.height * 0.8f),
                            stroke
                        )
                    }
                }

                Text(
                    text = "Driver Registration",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // Scrollable registration form
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = "Create Driver Account",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Enter your details to create an account.")

            Spacer(modifier = Modifier.height(20.dp))

            // Full name
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    nameError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Full Name") },
                singleLine = true,
                isError = nameError
            )

            if (nameError) {
                Text(
                    "Please enter your full name.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))




            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Email Address") },
                singleLine = true,
                isError = emailError.isNotEmpty(),
                supportingText = {
                    if (emailError.isNotEmpty()) {
                        Text(emailError)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                )
            )


            Spacer(modifier = Modifier.height(12.dp))
            // Driver license number
            OutlinedTextField(
                value = licenseNumber,
                onValueChange = {
                    licenseNumber = it
                    licenseError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Driver License Number") },
                singleLine = true,
                isError = licenseError
            )

            if (licenseError) {
                Text(
                    "Please enter your license number.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Phone number
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    phoneNumber = it
                    phoneError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Phone Number") },
                singleLine = true,
                isError = phoneError
            )

            if (phoneError) {
                Text(
                    "Please enter your phone number.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Password
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    passwordError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") },
                visualTransformation =
                    androidx.compose.ui.text.input.PasswordVisualTransformation(),
                singleLine = true,
                isError = passwordError
            )

            if (passwordError) {
                Text(
                    "Password must contain at least 6 characters.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Confirm password
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    confirmError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Confirm Password") },
                visualTransformation =
                    androidx.compose.ui.text.input.PasswordVisualTransformation(),
                singleLine = true,
                isError = confirmError
            )

            if (confirmError) {
                Text(
                    "Passwords do not match.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (success) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = "Registration details validated!",
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Register button

            Button(
                onClick = {
                    // Clear any previous Firebase error
                    firebaseError = ""

                    // Keep your existing field validation
                    nameError = fullName.isBlank()

                    emailError = when {
                        email.isBlank() ->
                            "Email address is required"

                        !android.util.Patterns.EMAIL_ADDRESS
                            .matcher(email.trim())
                            .matches() ->
                            "Enter a valid email address"

                        else -> ""
                    }

                    licenseError = licenseNumber.isBlank()
                    phoneError = phoneNumber.isBlank()
                    passwordError = password.length < 6
                    confirmError =
                        confirmPassword.isBlank() ||
                                confirmPassword != password

                    success =
                        !nameError &&
                                emailError.isEmpty() &&
                                !licenseError &&
                                !phoneError &&
                                !passwordError &&
                                !confirmError

                    // Create the Firebase account only if all fields are valid
                    if (success) {
                        isRegistering = true

                        FirebaseAuth.getInstance()
                            .createUserWithEmailAndPassword(
                                email.trim(),
                                password
                            )
                            .addOnCompleteListener { task ->
                                isRegistering = false

                                if (task.isSuccessful) {
                                    val user = FirebaseAuth.getInstance().currentUser

                                    if (user == null) {
                                        firebaseError = "Account created, but user details could not be loaded."
                                    } else {
                                        val driverProfile = hashMapOf(
                                            "uid" to user.uid,
                                            "fullName" to fullName.trim(),
                                            "email" to email.trim(),
                                            "licenseNumber" to licenseNumber.trim(),
                                            "phoneNumber" to phoneNumber.trim()
                                        )

                                        com.google.firebase.firestore.FirebaseFirestore
                                            .getInstance()
                                            .collection("drivers")
                                            .document(user.uid)
                                            .set(driverProfile)
                                            .addOnSuccessListener {
                                                onRegisterClick()
                                            }
                                            .addOnFailureListener { exception ->
                                                firebaseError =
                                                    "Account created, but saving driver details failed: " +
                                                            (exception.localizedMessage ?: "Please try again.")
                                            }
                                    }
                                } else {
                                    firebaseError =
                                        task.exception?.localizedMessage
                                            ?: "Registration failed. Please try again."
                                }

                            }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isRegistering
            ) {
                Text(
                    if (isRegistering) "Creating Account..."
                    else "Create Account"
                )
            }


            if (firebaseError.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = firebaseError,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Existing drivers can go to log in
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Already have an account?")

                TextButton(onClick = onLoginClick) {
                    Text("Log In")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@Composable
fun DriverLoginScreen(
    onLoginSuccess: () -> Unit,
    onBackClick: () -> Unit,
    onRegisterClick: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }
    var isLoggingIn by remember { mutableStateOf(false) }
    var firebaseError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Blue top bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 8.dp,
                    vertical = 4.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.9f, size.height / 2),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )
                        drawLine(
                            Color.White,
                            Offset(size.width * 0.45f, size.height * 0.2f),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )
                        drawLine(
                            Color.White,
                            Offset(size.width * 0.2f, size.height / 2),
                            Offset(size.width * 0.45f, size.height * 0.8f),
                            stroke
                        )
                    }
                }

                Text(
                    text = "Driver Log In",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Log in to check your document status.")

            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = false
                    firebaseError = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Email Address") },
                singleLine = true,
                isError = emailError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                )
            )

            /*  if (licenseError) {
                  Text(
                      text = "Enter your driver license number.",
                      color = MaterialTheme.colorScheme.error
                  )
              }*/
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    passwordError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") },
                singleLine = true,
                isError = passwordError,
                visualTransformation = if (passwordVisible) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    androidx.compose.ui.text.input.PasswordVisualTransformation()
                },
                trailingIcon = {
                    TextButton(
                        onClick = {
                            passwordVisible = !passwordVisible
                        }
                    ) {
                        Text(if (passwordVisible) "Hide" else "Show")
                    }
                }
            )

            if (passwordError) {
                Text(
                    text = "Enter your password.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(24.dp))


            Button(
                onClick = {
                    emailError = email.isBlank()
                    passwordError = password.isBlank()
                    firebaseError = ""

                    if (!emailError && !passwordError) {
                        isLoggingIn = true

                        FirebaseAuth.getInstance()
                            .signInWithEmailAndPassword(
                                email.trim(),
                                password
                            )
                            .addOnCompleteListener { task ->
                                isLoggingIn = false

                                if (task.isSuccessful) {
                                    onLoginSuccess()
                                } else {
                                    firebaseError =
                                        task.exception?.localizedMessage
                                            ?: "Login failed. Check your email and password."
                                }
                            }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !isLoggingIn
            ) {
                Text(
                    if (isLoggingIn) "Logging In..."
                    else "Log In"
                )
            }
            if (firebaseError.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = firebaseError,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Don't have an account?")

                TextButton(onClick = onRegisterClick) {
                    Text("Register")
                }
            }
        }
    }
}




@Composable
fun DriverDashboardScreen(
    onProfileClick: () -> Unit,
    onStatusClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFEAF3FF))
    ) {

        // BLUE HEADER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1769C2),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "🛡 RoadPass",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Driver Dashboard",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Welcome back, Driver!",
                    color = Color(0xFFEAF3FF),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            // MY PROFILE CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "👤  My Profile",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1769C2)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "View your personal and licence information.",
                        color = Color.DarkGray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onProfileClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1769C2)
                        )
                    ) {
                        Text("View My Profile")
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // DOCUMENT STATUS CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "📄  Check Document Status",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1769C2)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Check whether your documents are HELD or RELEASED.",
                        color = Color.DarkGray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onStatusClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1769C2)
                        )
                    ) {
                        Text("Check My Status")
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // LOGOUT
            OutlinedButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFD32F2F)
                )
            ) {
                Text("Log Out")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ROADPASS • DRIVER PORTAL",
                modifier = Modifier.fillMaxWidth(),
                color = Color.Gray,
                style = MaterialTheme.typography.labelSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}



@Composable
fun DriverProfileScreen(
    onBackClick: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    LaunchedEffect(Unit) {
        val user = auth.currentUser

        if (user == null) {
            isLoading = false
            errorMessage = "Please log in to view your profile."
        } else {
            db.collection("drivers")
                .document(user.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        fullName = document.getString("fullName") ?: ""
                        email = document.getString("email") ?: ""
                        licenseNumber =
                            document.getString("licenseNumber") ?: ""
                        phoneNumber =
                            document.getString("phoneNumber") ?: ""
                    } else {
                        errorMessage = "Driver profile not found."
                    }

                    isLoading = false
                }
                .addOnFailureListener { exception ->
                    errorMessage = exception.localizedMessage
                        ?: "Unable to retrieve your profile."
                    isLoading = false
                }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1769C2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.9f, size.height / 2),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.45f, size.height * 0.2f),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.2f, size.height / 2),
                            Offset(size.width * 0.45f, size.height * 0.8f),
                            stroke
                        )
                    }
                }


                Text(
                    text = "My Profile",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = "Personal Information",
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFF1769C2)
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFEAF3FF)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("Full Name")
                        Text(
                            fullName,
                            style = MaterialTheme.typography.titleMedium
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        Text("Email Address")
                        Text(
                            email,
                            style = MaterialTheme.typography.titleMedium
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        Text("Driver Licence Number")
                        Text(
                            licenseNumber,
                            style = MaterialTheme.typography.titleMedium
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        Text("Phone Number")
                        Text(
                            phoneNumber,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onBackClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Back to Dashboard")
            }
        }
    }
}



@Composable
fun CheckStatusScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    var licenseNumber by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf("") }

    var seizureRecords by remember {
        mutableStateOf<List<Map<String, Any?>>>(emptyList())
    }

    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // BLUE TOP BAR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                IconButton(onClick = onBackClick) {
                    Canvas(
                        modifier = Modifier.size(24.dp)
                    ) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.9f, size.height / 2),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.45f, size.height * 0.2f),
                            Offset(size.width * 0.2f, size.height / 2),
                            stroke
                        )

                        drawLine(
                            Color.White,
                            Offset(size.width * 0.2f, size.height / 2),
                            Offset(size.width * 0.45f, size.height * 0.8f),
                            stroke
                        )
                    }
                }

                Text(
                    text = "Check Document Status",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // SCREEN CONTENT
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Document Status",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Enter your driver licence number to check your document."
            )

            Spacer(modifier = Modifier.height(24.dp))

            // LICENCE NUMBER INPUT
            OutlinedTextField(
                value = licenseNumber,
                onValueChange = {
                    licenseNumber = it
                    searched = false
                    searchError = false
                    profileError = ""
                    seizureRecords = emptyList()
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("Driver Licence Number")
                },
                placeholder = {
                    Text("Enter licence number")
                },
                singleLine = true,
                isError = searchError
            )

            if (searchError) {
                Text(
                    text = "Please enter your licence number.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CHECK STATUS BUTTON
            Button(
                onClick = {

                    searchError = licenseNumber.isBlank()
                    searched = false
                    profileError = ""
                    seizureRecords = emptyList()

                    if (!searchError) {

                        val user = auth.currentUser

                        if (user == null) {

                            profileError =
                                "Please log in to check your status."

                        } else {

                            isSearching = true

                            // FIRST: VERIFY DRIVER PROFILE
                            db.collection("drivers")
                                .document(user.uid)
                                .get()
                                .addOnSuccessListener { document ->

                                    if (!document.exists()) {

                                        isSearching = false

                                        profileError =
                                            "Your driver profile was not found."

                                    } else {

                                        val savedLicense =
                                            document.getString("licenseNumber") ?: ""

                                        // VERIFY LICENCE NUMBER
                                        if (!savedLicense.equals(
                                                licenseNumber.trim(),
                                                ignoreCase = true
                                            )
                                        ) {

                                            isSearching = false

                                            profileError =
                                                "This licence number does not match your profile."

                                        } else {
                                            val repository = OfflineRecordRepository(context)
                                            repository.saveDriverLicense(savedLicense)
                                            if (repository.isBackgroundCheckEnabled()) {
                                                WorkManagerScheduler.schedulePeriodicStatusCheck(
                                                    context,
                                                    12,
                                                    savedLicense
                                                )
                                            }

                                            // SECOND: RETRIEVE SEIZURE RECORDS
                                            db.collection("seizureRecords")
                                                .whereEqualTo(
                                                    "licenseNumber",
                                                    savedLicense
                                                )
                                                .get()
                                                .addOnSuccessListener { result ->

                                                    seizureRecords =
                                                        result.documents.mapNotNull {
                                                            it.data
                                                        }

                                                    searched = true
                                                    isSearching = false
                                                }
                                                .addOnFailureListener { exception ->

                                                    isSearching = false

                                                    profileError =
                                                        "Unable to retrieve document status: ${exception.localizedMessage}"
                                                }
                                        }
                                    }
                                }
                                .addOnFailureListener { exception ->

                                    isSearching = false

                                    profileError =
                                        "Unable to verify your profile: ${exception.localizedMessage}"
                                }
                        }
                    }
                },
                enabled = !isSearching,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {

                if (isSearching) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )

                } else {

                    Text("Check Status")
                }
            }

            if (isSearching) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Retrieving your latest records...")
            }

            // ERROR MESSAGE
            if (profileError.isNotBlank()) {

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = profileError,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // DISPLAY SEIZURE RECORDS ONLY
            if (searched) {

                Text(
                    text = "Seizure Records",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (seizureRecords.isEmpty()) {

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No seizure records found for your licence number.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                } else {

                    seizureRecords.forEachIndexed { index, record ->

                        val status =
                            record["status"]?.toString() ?: "Not available"

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {

                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {

                                Text(
                                    text = "Seizure Record ${index + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Document Type")

                                Text(
                                    record["documentType"]?.toString()
                                        ?: "Not available"
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Reason for Seizure")

                                Text(
                                    record["reason"]?.toString()
                                        ?: "Not available"
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Officer Station")

                                Text(
                                    record["station"]?.toString()
                                        ?: "Not available"
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Date and Time")

                                Text(
                                    record["dateTime"]?.toString()
                                        ?: "Not available"
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Text("Current Document Status")

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    color = when (status.uppercase()) {
                                        "HELD" -> Color(0xFFFFE0B2)
                                        "RELEASED" -> Color(0xFFC8E6C9)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {

                                    Text(
                                        text = status,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 8.dp
                                        ),
                                        color = Color.DarkGray,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



// --------------------------------------
//  its HOME SCREEN
// --------------------------------------

@Composable
fun HomeScreen(
    onDriverClick: () -> Unit,
    onOfficerClick: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "RoadPass",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(
            modifier = Modifier.height(12.dp)
        )

        Text(
            text = "Your documents. Your journey.",
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(
            modifier = Modifier.height(40.dp)
        )

        Text(
            text = "Who are you?",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(
            modifier = Modifier.height(24.dp)
        )

        Button(
            onClick = onDriverClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Text(
                text = "I am a Driver",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        OutlinedButton(
            onClick = onOfficerClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Text(
                text = "I am a Traffic Officer",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

// --------------------------------------
// ROLE SCREEN
// --------------------------------------


@Composable


fun RoleScreen(
    role: String,
    onBackClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "RoadPass",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "$role Access",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRegisterClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Driver Registration")
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onLoginClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Driver Log In")
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onBackClick) {
            Text("Back to Home")
        }
    }
}


 //LOG SEIZURE SCREEN




@Composable

fun OfficerLoginScreen(
    onLoginSuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    var officerEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "RoadPass",
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Traffic Officer Login",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = officerEmail,
                onValueChange = {
                    officerEmail = it
                    errorMessage = ""
                },
                label = { Text("Officer Email") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = ""
                },
                label = { Text("Password") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation =
                    androidx.compose.ui.text.input.PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (officerEmail.isBlank() || password.isBlank()) {
                        errorMessage = "Please enter your officer email and password."
                    } else {
                        isLoading = true
                        errorMessage = ""

                        auth.signInWithEmailAndPassword(
                            officerEmail.trim(),
                            password
                        ).addOnCompleteListener { task ->

                            if (task.isSuccessful) {
                                val uid = auth.currentUser?.uid

                                if (uid == null) {
                                    isLoading = false
                                    errorMessage = "Unable to verify officer account."
                                    auth.signOut()
                                } else {
                                    db.collection("officers")
                                        .document(uid)
                                        .get()
                                        .addOnSuccessListener { document ->

                                            isLoading = false

                                            if (document.exists() &&
                                                document.getString("role") == "officer"
                                            ) {
                                                onLoginSuccess()
                                            } else {
                                                auth.signOut()
                                                errorMessage =
                                                    "Access denied. This account is not authorized as an officer."
                                            }
                                        }
                                        .addOnFailureListener {
                                            isLoading = false
                                            auth.signOut()
                                            errorMessage =
                                                "Unable to verify officer authorization. Please try again."
                                        }
                                }
                            } else {
                                isLoading = false
                                errorMessage =
                                    "Invalid officer email or password."
                            }
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Log In")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onBackClick,
                enabled = !isLoading
            ) {
                Text("Back to Home")
            }
        }
    }





@Composable
fun LogSeizureScreen(
    onBackToHome: () -> Unit
) {
    var licenseNumber by remember { mutableStateOf("") }
    var documentType by remember { mutableStateOf("License") }
    var reason by remember { mutableStateOf("") }
    var officerID by remember { mutableStateOf("") }
    var station by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }

    var isSaving by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    var licenseError by remember { mutableStateOf(false) }
    var reasonError by remember { mutableStateOf(false) }
    var officerIDError by remember { mutableStateOf(false) }
    var stationError by remember { mutableStateOf(false) }
    var timeDateError by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    Column(modifier = Modifier.fillMaxSize()) {

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1976D2),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToHome
                ) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.9f, size.height / 2),
                            end = Offset(size.width * 0.2f, size.height / 2),
                            strokeWidth = stroke
                        )

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.45f, size.height * 0.2f),
                            end = Offset(size.width * 0.2f, size.height / 2),
                            strokeWidth = stroke
                        )

                        drawLine(
                            color = Color.White,
                            start = Offset(size.width * 0.2f, size.height / 2),
                            end = Offset(size.width * 0.45f, size.height * 0.8f),
                            strokeWidth = stroke
                        )
                    }
                }
                Text(
                    text = "Log Seizure",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Driver Licence Number")
            OutlinedTextField(
                value = licenseNumber,
                onValueChange = {
                    licenseNumber = it
                    licenseError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Enter driver licence number") },
                singleLine = true,
                isError = licenseError
            )
            if (licenseError) {
                Text("Licence number is required.", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Document Type", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = documentType == "License",
                    onClick = { documentType = "License" }
                )
                Text("License")

                Spacer(modifier = Modifier.width(16.dp))

                RadioButton(
                    selected = documentType == "GR Receipt",
                    onClick = { documentType = "GR Receipt" }
                )
                Text("GR Receipt")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Reason for Confiscation")
            OutlinedTextField(
                value = reason,
                onValueChange = {
                    reason = it
                    reasonError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Enter reason") },
                minLines = 2,
                isError = reasonError
            )
            if (reasonError) {
                Text("Reason is required.", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Officer Identification Number")
            OutlinedTextField(
                value = officerID,
                onValueChange = {
                    officerID = it
                    officerIDError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Enter officer ID") },
                singleLine = true,
                isError = officerIDError
            )
            if (officerIDError) {
                Text("Officer ID is required.", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Station / Place of Seizure")
            OutlinedTextField(
                value = station,
                onValueChange = {
                    station = it
                    stationError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Enter station or place") },
                singleLine = true,
                isError = stationError
            )
            if (stationError) {
                Text("Station is required.", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Document Status", style = MaterialTheme.typography.titleMedium)
            Surface(
                color = Color(0xFFFFE0B2),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    "HELD (New seizure)",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = Color(0xFF8A4500)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Date and Time")
            OutlinedTextField(
                value = dateTime,
                onValueChange = {
                    dateTime = it
                    timeDateError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Enter date and time") },
                placeholder = { Text("e.g. 02/11/2026 10:30") },
                singleLine = true,
                isError = timeDateError
            )
            if (timeDateError) {
                Text("Date and time are required.", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (successMessage.isNotEmpty()) {
                Text(successMessage, color = Color(0xFF2E7D32))
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (errorMessage.isNotEmpty()) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    licenseError = licenseNumber.isBlank()
                    reasonError = reason.isBlank()
                    officerIDError = officerID.isBlank()
                    stationError = station.isBlank()
                    timeDateError = dateTime.isBlank()

                    successMessage = ""
                    errorMessage = ""

                    if (
                        !licenseError &&
                        !reasonError &&
                        !officerIDError &&
                        !stationError &&
                        !timeDateError
                    ) {
                        val officerUid = FirebaseAuth.getInstance().currentUser?.uid

                        if (officerUid == null) {
                            errorMessage = "Please log in as an officer."
                        } else {
                            isSaving = true

                            val record = hashMapOf(
                                "licenseNumber" to licenseNumber.trim(),
                                "documentType" to documentType,
                                "reason" to reason.trim(),
                                "officerID" to officerID.trim(),
                                "station" to station.trim(),
                                "status" to "HELD",
                                "dateTime" to dateTime.trim(),
                                "officerUid" to officerUid,
                                "createdAt" to System.currentTimeMillis(),
                                "statusHistory" to listOf(
                                    mapOf(
                                        "status" to "HELD",
                                        "dateTime" to dateTime.trim(),
                                        "changedBy" to officerUid
                                    )
                                )
                            )

                            db.collection("seizureRecords")
                                .add(record)
                                .addOnSuccessListener {
                                    isSaving = false
                                    successMessage = "Seizure record saved successfully."

                                    licenseNumber = ""
                                    reason = ""
                                    officerID = ""
                                    station = ""
                                    dateTime = ""
                                    documentType = "License"
                                }
                                .addOnFailureListener { exception ->
                                    isSaving = false
                                    // Save locally & queue for background WorkManager sync
                                    val repository = OfflineRecordRepository(context)
                                    repository.queuePendingSeizureRecord(record)
                                    WorkManagerScheduler.triggerImmediateSync(context)

                                    successMessage = "Seizure record saved locally (will sync automatically in background)."
                                    licenseNumber = ""
                                    reason = ""
                                    officerID = ""
                                    station = ""
                                    dateTime = ""
                                    documentType = "License"
                                }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Submit Seizure")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onBackToHome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Back to Dashboard")
            }
        }
    }
}


// PREVIEW


@Preview(showBackground = true)
@Composable
fun LogSeizurePreview() {
    MaterialTheme {
        LogSeizureScreen(
            onBackToHome = {}
        )
    }

}