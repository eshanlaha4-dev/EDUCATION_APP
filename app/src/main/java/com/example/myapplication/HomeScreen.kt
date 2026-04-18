package com.example.myapplication

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.ktx.Firebase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.storage.ktx.storage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentUser: FirebaseUser,
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { Firebase.database.reference }
    val appPreferences by remember(context) {
        AppPreferencesRepository.observe(context)
    }.collectAsState(initial = AppUiPreferences())
    var selectedTabIndex by rememberSaveable(currentUser.uid) { mutableIntStateOf(0) }
    var selectedCourse by remember { mutableStateOf<NewCourseData?>(null) }
    var filterCategory by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showOfferDialog by remember { mutableStateOf(false) }
    var courseViewFilter by remember(currentUser.uid) { mutableStateOf(CourseViewFilter.All) }
    var wishlistCourses by remember(currentUser.uid) { mutableStateOf(setOf<String>()) }
    var enrolledCourses by remember(currentUser.uid) { mutableStateOf(setOf<String>()) }
    var profileImageUri by remember(currentUser.uid) { mutableStateOf<Uri?>(null) }
    var downloadedResources by remember(currentUser.uid) { mutableStateOf(emptyList<String>()) }
    var quizHistory by remember(currentUser.uid) { mutableStateOf(emptyList<QuizAttemptRecord>()) }
    var remoteDataLoaded by remember(currentUser.uid) { mutableStateOf(false) }
    
    // User Profile State
    var userName by remember(currentUser.uid) { mutableStateOf(currentUser.displayNameOrFallback()) }
    var userEmail by remember(currentUser.uid) { mutableStateOf(currentUser.email ?: "No email available") }
    var userPhone by remember(currentUser.uid) { mutableStateOf("+91 0000000000") }

    val tabs = listOf("Home", "Courses", "Live", "Quiz", "Notes", "Result", "Profile")
    
    // Theme Colors
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF8F9FE)
    val navBarColor = if (isDarkMode) Color(0xFF262626) else Color.White

    LaunchedEffect(appPreferences.selectedCourseFilter, currentUser.uid) {
        courseViewFilter = CourseViewFilter.entries.firstOrNull {
            it.name == appPreferences.selectedCourseFilter
        } ?: CourseViewFilter.All
    }

    DisposableEffect(currentUser.uid) {
        val listener: ValueEventListener = UserLearningRepository.observeUserState(
            database = database,
            userId = currentUser.uid,
            onStateChange = { state ->
                if (state.hasRemoteData) {
                    val profile = state.profile
                    userName = profile.name.ifBlank { currentUser.displayNameOrFallback() }
                    userEmail = profile.email.ifBlank { currentUser.email ?: "No email available" }
                    userPhone = profile.phone.ifBlank { "+91 0000000000" }
                    profileImageUri = profile.profileImageUri.takeIf { it.isNotBlank() }?.toUri()
                    wishlistCourses = state.wishlistCourses
                    enrolledCourses = state.enrolledCourses
                    downloadedResources = state.downloadedResources
                    quizHistory = state.quizHistory
                }
                remoteDataLoaded = true
            },
            onError = { error ->
                remoteDataLoaded = true
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            }
        )
        onDispose {
            UserLearningRepository.removeObserver(database, currentUser.uid, listener)
        }
    }

    LaunchedEffect(remoteDataLoaded, userName, userEmail, userPhone, profileImageUri) {
        if (!remoteDataLoaded) return@LaunchedEffect
        UserLearningRepository.saveUserProfile(
            database = database,
            userId = currentUser.uid,
            profile = UserProfileData(
                name = userName,
                email = userEmail,
                phone = userPhone,
                profileImageUri = profileImageUri?.toString().orEmpty()
            )
        )
    }

    LaunchedEffect(remoteDataLoaded, wishlistCourses, enrolledCourses, downloadedResources) {
        if (!remoteDataLoaded) return@LaunchedEffect
        UserLearningRepository.saveCollections(
            database = database,
            userId = currentUser.uid,
            wishlistCourses = wishlistCourses,
            enrolledCourses = enrolledCourses,
            downloadedResources = downloadedResources
        )
    }

    LaunchedEffect(courseViewFilter) {
        AppPreferencesRepository.setSelectedCourseFilter(context, courseViewFilter)
    }

    if (showOfferDialog) {
        AlertDialog(
            onDismissRequest = { showOfferDialog = false },
            title = { Text("Special Limited Offer!", fontWeight = FontWeight.Bold) },
            text = { 
                Column {
                    Text("Congratulations $userName!")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Get 50% INSTANT DISCOUNT on all Premium Courses.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Color(0xFFE8EAF6),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Promo Code: WELCOME50",
                            modifier = Modifier.padding(12.dp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A237E)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { 
                        showOfferDialog = false
                        selectedTabIndex = 1 // Navigate to Courses tab
                        Toast.makeText(context, "Discount applied! Browse your courses.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text("View Discounted Courses")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOfferDialog = false }) {
                    Text("Maybe Later")
                }
            },
            containerColor = if (isDarkMode) Color(0xFF1F1F1F) else Color.White,
            titleContentColor = if (isDarkMode) Color.White else Color.Black,
            textContentColor = if (isDarkMode) Color.LightGray else Color.DarkGray
        )
    }

    if (selectedCourse != null) {
        CourseDetailScreen(
            course = selectedCourse!!,
            onBack = { selectedCourse = null },
            isDarkMode = isDarkMode,
            isEnrolled = enrolledCourses.contains(selectedCourse!!.title),
            onEnrollToggle = { course ->
                val wasEnrolled = enrolledCourses.contains(course.title)
                enrolledCourses = enrolledCourses.toggle(course.title)
                Toast.makeText(
                    context,
                    if (wasEnrolled) "${course.title} removed from My Courses" else "${course.title} added to My Courses",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    } else {
        Scaffold(
            bottomBar = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(30.dp),
                    color = navBarColor,
                    shadowElevation = 18.dp
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(tabs.size) { index ->
                            val title = tabs[index]
                            val isSelected = selectedTabIndex == index
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        selectedTabIndex = index
                                        if (index != 1) filterCategory = null
                                    },
                                shape = RoundedCornerShape(22.dp),
                                color = if (isSelected) Color(0xFF1A237E) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = when (index) {
                                            0 -> Icons.Default.Home
                                            1 -> Icons.Default.Book
                                            2 -> Icons.Default.LiveTv
                                            3 -> Icons.Default.Quiz
                                            4 -> Icons.Default.Notes
                                            5 -> Icons.Default.Assessment
                                            else -> Icons.Default.Person
                                        },
                                        contentDescription = title,
                                        tint = if (isSelected) Color.White else if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = title,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(bgColor)
            ) {
                if (selectedTabIndex == 0) {
                    HomeTopBar(userName, onLogout, isDarkMode = isDarkMode)
                }

                when (selectedTabIndex) {
                    0 -> MainHomeContent(
                        userName = userName,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onCourseClick = { course -> selectedCourse = course },
                        onOfferClick = { showOfferDialog = true },
                        onCategoryClick = { 
                            filterCategory = it
                            courseViewFilter = CourseViewFilter.All
                            selectedTabIndex = 1 
                        },
                        isDarkMode = isDarkMode,
                        wishlistCourses = wishlistCourses,
                        onSeeAllClick = {
                            courseViewFilter = CourseViewFilter.All
                            filterCategory = null
                            selectedTabIndex = 1
                        },
                        onWishlistToggle = { course ->
                            val wasWishlisted = wishlistCourses.contains(course.title)
                            wishlistCourses = wishlistCourses.toggle(course.title)
                            Toast.makeText(
                                context,
                                if (wasWishlisted) "${course.title} removed from wishlist" else "${course.title} added to wishlist",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                    1 -> AllCoursesContent(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onCourseClick = { course -> selectedCourse = course },
                        filterCategory = filterCategory,
                        activeFilter = courseViewFilter,
                        wishlistCourses = wishlistCourses,
                        enrolledCourses = enrolledCourses,
                        isDarkMode = isDarkMode,
                        onWishlistToggle = { course ->
                            val wasWishlisted = wishlistCourses.contains(course.title)
                            wishlistCourses = wishlistCourses.toggle(course.title)
                            Toast.makeText(
                                context,
                                if (wasWishlisted) "${course.title} removed from wishlist" else "${course.title} added to wishlist",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                    2 -> LiveClassesContent(isDarkMode)
                    3 -> QuizContent(
                        isDarkMode = isDarkMode,
                        quizHistory = quizHistory,
                        onQuizCompleted = { attempt ->
                            quizHistory = listOf(attempt) + quizHistory
                            UserLearningRepository.saveQuizAttempt(
                                database = database,
                                userId = currentUser.uid,
                                attempt = attempt
                            )
                        }
                    )
                    4 -> NotesContent(
                        isDarkMode = isDarkMode,
                        downloadedResources = downloadedResources,
                        onToggleDownload = { note ->
                            downloadedResources = if (downloadedResources.contains(note)) {
                                downloadedResources - note
                            } else {
                                downloadedResources + note
                            }
                        }
                    )
                    5 -> ResultContent(
                        isDarkMode = isDarkMode,
                        enrolledCount = enrolledCourses.size,
                        quizHistory = quizHistory
                    )
                    6 -> ProfileContent(
                        initialName = userName,
                        initialEmail = userEmail,
                        initialPhone = userPhone,
                        userId = currentUser.uid,
                        accountName = userName,
                        onUpdateProfile = { name, email, phone ->
                            userName = name
                            userEmail = email
                            userPhone = phone
                        },
                        onOpenMyCourses = {
                            courseViewFilter = CourseViewFilter.Enrolled
                            selectedTabIndex = 1
                        },
                        onOpenWishlist = {
                            courseViewFilter = CourseViewFilter.Wishlist
                            selectedTabIndex = 1
                        },
                        onLogout = onLogout,
                        isDarkMode = isDarkMode,
                        onDarkModeChange = onDarkModeChange,
                        accountEmail = currentUser.email ?: userEmail,
                        profileImageUri = profileImageUri,
                        onProfileImageChange = { profileImageUri = it },
                        downloadedResources = downloadedResources,
                        onClearDownloads = {
                            downloadedResources = emptyList()
                            Toast.makeText(context, "Downloads cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LiveClassesContent(isDarkMode: Boolean) {
    val context = LocalContext.current
    val textColor = if (isDarkMode) Color.White else Color.Black
    val mutedColor = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val liveClasses = remember {
        listOf(
            LiveClassItem("Mathematics Live Revision", "Maths", "Starts at 5:00 PM", youtubeSearchUrl("live class class 10 maths revision"), Color(0xFF2979FF)),
            LiveClassItem("Science Concept Session", "Science", "Starts at 6:00 PM", youtubeSearchUrl("live class science concepts for students"), Color(0xFF00A884)),
            LiveClassItem("English Grammar Live", "English", "Starts at 7:00 PM", youtubeSearchUrl("live class english grammar for school students"), Color(0xFFE76F51)),
            LiveClassItem("Android Coding Workshop", "Coding", "Starts at 8:00 PM", youtubeSearchUrl("live android development workshop kotlin"), Color(0xFF3D7DFF))
        )
    }
    val studyVideosBySubject = remember { studyVideoCatalog().groupBy { it.subject } }
    
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Learning Video Library", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Browse premium study videos by subject or join a live session when you want guided learning.", color = mutedColor, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item {
                Text("Today’s Live Sessions", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                Spacer(modifier = Modifier.height(10.dp))
            }

            items(liveClasses) { item ->
                LiveSessionCard(
                    item = item,
                    isDarkMode = isDarkMode,
                    onClick = {
                        openExternalLink(
                            context = context,
                            url = item.youtubeUrl,
                            fallbackMessage = "Unable to open the live class."
                        )
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Study Videos", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Tap any video card to continue on YouTube.", color = mutedColor, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (studyVideosBySubject.isEmpty()) {
                item {
                    ContentEmptyState(
                        title = "No study videos yet",
                        message = "Add local sample videos here to build a structured learning library.",
                        isDarkMode = isDarkMode
                    )
                }
            } else {
                studyVideosBySubject.forEach { (subject, videos) ->
                    item {
                        SubjectHeader(subject = subject, isDarkMode = isDarkMode)
                    }
                    items(videos) { video ->
                        StudyVideoCard(
                            video = video,
                            isDarkMode = isDarkMode,
                            onClick = {
                                openExternalLink(
                                    context = context,
                                    url = video.youtubeUrl,
                                    fallbackMessage = "Unable to open the video."
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuizContent(
    isDarkMode: Boolean,
    quizHistory: List<QuizAttemptRecord>,
    onQuizCompleted: (QuizAttemptRecord) -> Unit
) {
    val textColor = if (isDarkMode) Color.White else Color.Black
    val quizItems = remember { sampleQuizList() }
    val subjects = remember(quizItems) { listOf("All") + quizItems.map { it.subject }.distinct() }
    var selectedSubject by remember { mutableStateOf("All") }
    val visibleQuizzes = remember(selectedSubject, quizItems) {
        if (selectedSubject == "All") quizItems else quizItems.filter { it.subject == selectedSubject }
    }
    var activeQuiz by remember { mutableStateOf(quizItems.first()) }
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var submittedAnswer by remember { mutableStateOf<String?>(null) }
    var showQuizDialog by remember { mutableStateOf(false) }
    val attemptCount = quizHistory.size
    
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Daily Quiz & Tests", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(10.dp))
        Text("Choose a subject and start practicing", color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isDarkMode) Color(0xFF1C2435) else Color.White,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Saved Attempts", color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, fontSize = 12.sp)
                    Text("$attemptCount quizzes", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                val averageScore = quizHistory.map { it.scorePercent }.average().takeIf { !it.isNaN() }?.toInt() ?: 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1A237E).copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (attemptCount == 0) "Start Now" else "Avg $averageScore%",
                        color = Color(0xFF1A237E),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(subjects) { subject ->
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    label = { Text(subject) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1A237E),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        
        visibleQuizzes.forEach { item ->
            val latestAttempt = quizHistory.firstOrNull { it.examTitle == item.title }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable {
                    activeQuiz = item
                    selectedAnswer = null
                    submittedAnswer = null
                    showQuizDialog = true
                },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White),
                elevation = CardDefaults.cardElevation(5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.Bold, color = textColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.subject, color = Color(0xFF1A237E), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        latestAttempt?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Last score: ${it.scorePercent}% • ${it.lastUpdated}",
                                color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF1A237E))
                }
            }
        }
    }

    if (showQuizDialog) {
        AlertDialog(
            onDismissRequest = { showQuizDialog = false },
            title = { Text(activeQuiz.title) },
            text = {
                Column {
                    Text(activeQuiz.question, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    activeQuiz.options.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = submittedAnswer == null) { selectedAnswer = option }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedAnswer == option,
                                onClick = {
                                    if (submittedAnswer == null) {
                                        selectedAnswer = option
                                    }
                                }
                            )
                            Text(option)
                        }
                    }
                    if (submittedAnswer != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (submittedAnswer == activeQuiz.correctAnswer) {
                                "Correct! ${activeQuiz.explanation}"
                            } else {
                                "Correct answer: ${activeQuiz.correctAnswer}. ${activeQuiz.explanation}"
                            },
                            color = if (submittedAnswer == activeQuiz.correctAnswer) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (submittedAnswer == null && selectedAnswer != null) {
                        val finalAnswer = selectedAnswer ?: return@TextButton
                        submittedAnswer = finalAnswer
                        val isCorrect = finalAnswer == activeQuiz.correctAnswer
                        val submittedAt = System.currentTimeMillis()
                        onQuizCompleted(
                            QuizAttemptRecord(
                                attemptId = "",
                                subject = activeQuiz.subject,
                                examTitle = activeQuiz.title,
                                correctAnswers = if (isCorrect) 1 else 0,
                                totalQuestions = 1,
                                scorePercent = if (isCorrect) 100 else 0,
                                status = if (isCorrect) "Passed" else "Needs Practice",
                                lastUpdated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a")),
                                submittedAt = submittedAt
                            )
                        )
                    } else {
                        showQuizDialog = false
                    }
                }) {
                    Text(
                        when {
                            selectedAnswer == null -> "Close"
                            submittedAnswer == null -> "Submit"
                            else -> "Done"
                        }
                    )
                }
            }
        )
    }
}

@Composable
fun NotesContent(
    isDarkMode: Boolean,
    downloadedResources: List<String>,
    onToggleDownload: (String) -> Unit
) {
    val context = LocalContext.current
    val textColor = if (isDarkMode) Color.White else Color.Black
    val mutedColor = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val notesBySubject = remember { studyNoteCatalog().groupBy { it.subject } }
    
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Study Notes Library", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Subject-wise notes and revision material for BCA and computer science topics.", color = mutedColor, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(20.dp))
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (notesBySubject.isEmpty()) {
                item {
                    ContentEmptyState(
                        title = "No study notes yet",
                        message = "Add local note data here to create a structured study material section.",
                        isDarkMode = isDarkMode
                    )
                }
            } else {
                notesBySubject.forEach { (subject, notes) ->
                    item {
                        SubjectHeader(subject = subject, isDarkMode = isDarkMode)
                    }

                    items(notes) { note ->
                        val isDownloaded = downloadedResources.contains(note.title)
                        StudyNoteCard(
                            note = note,
                            isDarkMode = isDarkMode,
                            isDownloaded = isDownloaded,
                            onOpen = {
                                openExternalLink(
                                    context = context,
                                    url = note.pdfUrl,
                                    fallbackMessage = "Unable to open the study note."
                                )
                            },
                            onToggleDownload = {
                                onToggleDownload(note.title)
                                Toast.makeText(
                                    context,
                                    if (isDownloaded) "${note.title} removed from downloads" else "${note.title} saved for offline access",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectHeader(subject: String, isDarkMode: Boolean) {
    Text(
        text = subject,
        color = if (isDarkMode) Color.White else Color(0xFF1A237E),
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun ContentEmptyState(
    title: String,
    message: String,
    isDarkMode: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = if (isDarkMode) Color.White else Color(0xFF10203A), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(message, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun LiveSessionCard(
    item: LiveClassItem,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (isDarkMode) Color.White else Color.Black
    val mutedColor = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(item.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = item.accent)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = item.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            item.subject,
                            color = item.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Text(item.timeLabel, fontSize = 12.sp, color = mutedColor)
                }
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = item.accent)
        }
    }
}

@Composable
private fun StudyVideoCard(
    video: StudyVideo,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val cardColor = if (isDarkMode) Color(0xFF1C2435) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val mutedColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF667085)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(video.accent.copy(alpha = 0.90f), video.accent.copy(alpha = 0.45f))
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = video.subject,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.Black.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = video.duration,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                        Text(
                            text = "Tap to watch on YouTube",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(video.title, color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text("Structured video lesson", color = mutedColor, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun StudyNoteCard(
    note: StudyNote,
    isDarkMode: Boolean,
    isDownloaded: Boolean,
    onOpen: () -> Unit,
    onToggleDownload: () -> Unit
) {
    val cardColor = if (isDarkMode) Color(0xFF1C2435) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val mutedColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF667085)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(5.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = note.accent.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = note.accent,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(note.title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${note.subject} • ${note.size}", color = mutedColor, fontSize = 12.sp)
            }
            TextButton(onClick = onOpen) {
                Text("Open", fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onToggleDownload) {
                Icon(
                    imageVector = if (isDownloaded) Icons.Default.Delete else Icons.Default.Download,
                    contentDescription = if (isDownloaded) "Remove download" else "Save offline",
                    tint = if (isDownloaded) Color(0xFFD32F2F) else note.accent
                )
            }
        }
    }
}

@Composable
fun ProgressContent(isDarkMode: Boolean, enrolledCount: Int = 0) {
    val textColor = if (isDarkMode) Color.White else Color.Black
    val progressValue = when {
        enrolledCount >= 4 -> 0.9f
        enrolledCount == 3 -> 0.75f
        enrolledCount == 2 -> 0.55f
        enrolledCount == 1 -> 0.3f
        else -> 0.1f
    }
    val progressPercent = (progressValue * 100).toInt()
    
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Learning Progress", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF262626) else Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Overall Completion", fontWeight = FontWeight.Bold, color = textColor)
                    Text("$progressPercent%", fontWeight = FontWeight.Bold, color = Color(0xFF1A237E))
                }
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progressValue },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                    color = Color(0xFF1A237E),
                    trackColor = Color(0xFFE8EAF6)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text("$enrolledCount active courses enrolled", fontSize = 14.sp, color = if (isDarkMode) Color.LightGray else Color.Gray)
            }
        }
    }
}

@Composable
fun ResultContent(
    isDarkMode: Boolean,
    enrolledCount: Int = 0,
    quizHistory: List<QuizAttemptRecord> = emptyList()
) {
    val textColor = if (isDarkMode) Color.White else Color.Black
    val mutedColor = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
    val subjectResults = remember(quizHistory) { quizHistory.toSubjectResults() }
    val subjects = remember(subjectResults) { listOf("All") + subjectResults.map { it.subject }.distinct() }
    var selectedSubject by remember { mutableStateOf("All") }
    val visibleResults = remember(selectedSubject, subjectResults) {
        if (selectedSubject == "All") subjectResults else subjectResults.filter { it.subject == selectedSubject }
    }
    val overallAverage = visibleResults.map { it.scorePercent }.average().takeIf { !it.isNaN() }?.toInt() ?: 0

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Subject Results", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Har subject ka latest score aur saved quiz result yahan milega.", color = mutedColor, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Overall Result", color = mutedColor, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("$overallAverage%", color = Color(0xFF1A237E), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${quizHistory.size} saved quiz attempts • $enrolledCount active courses", color = mutedColor, fontSize = 12.sp)
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1A237E).copy(alpha = 0.12f)
                ) {
                    Text(
                        text = when {
                            quizHistory.isEmpty() -> "No Results Yet"
                            overallAverage >= 75 -> "Great Progress"
                            else -> "Keep Practicing"
                        },
                        color = Color(0xFF1A237E),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(subjects) { subject ->
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    label = { Text(subject) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1A237E),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (visibleResults.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Abhi tak koi result save nahi hua.", color = textColor, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Quiz tab me jaake subject-wise test do. Result yahan automatically aa jayega.", color = mutedColor, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visibleResults) { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.subject, color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(result.examTitle, color = mutedColor, fontSize = 12.sp)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = result.accent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = result.status,
                                        color = result.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Score", color = mutedColor, fontSize = 12.sp)
                                    Text("${result.scorePercent}%", color = result.accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Correct Answers", color = mutedColor, fontSize = 12.sp)
                                    Text("${result.correctAnswers}/${result.totalQuestions}", color = textColor, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { result.scorePercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(30.dp)),
                                color = result.accent,
                                trackColor = if (isDarkMode) Color(0xFF2A344A) else Color(0xFFEAF0FF)
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Last updated: ${result.lastUpdated}", color = mutedColor, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    course: NewCourseData,
    onBack: () -> Unit,
    isDarkMode: Boolean = false,
    isEnrolled: Boolean = false,
    onEnrollToggle: (NewCourseData) -> Unit = {}
) {
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF8F9FE)
    val topBarColor = if (isDarkMode) Color(0xFF1F1F1F) else Color(0xFF1A237E)
    val context = LocalContext.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course.title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = topBarColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .background(bgColor)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    course.courseIconColor.copy(alpha = 0.3f),
                                    course.courseIconColor.copy(alpha = 0.1f)
                                )
                            )
                        )
                        .clickable {
                            val url = course.youtubeUrl
                            if (!url.isNullOrEmpty()) {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = url.toUri()
                                    setPackage("com.google.android.youtube")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    // YouTube app not installed, open in browser
                                    val webIntent = Intent(Intent.ACTION_VIEW, url.toUri())
                                    context.startActivity(webIntent)
                                }
                            } else {
                                Toast.makeText(context, "YouTube link not available", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (course.courseIcon != null) {
                            Icon(
                                imageVector = course.courseIcon,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = course.courseIconColor
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = Color(0xFF1A237E)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Watch Intro Video on YouTube", color = course.courseIconColor, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                Text(course.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (isDarkMode) Color.White else Color.Black)
                Text(course.instructor, fontSize = 14.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Category: ${course.category} | ${course.price}", fontSize = 12.sp, color = course.courseIconColor, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                Text("Course Syllabus", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = course.courseIconColor)
                Spacer(modifier = Modifier.height(12.dp))
            }

            items(course.syllabus) { topic ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(topic, fontSize = 16.sp)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
                Button(
                    onClick = {
                        onEnrollToggle(course)
                        if (!course.youtubeUrl.isNullOrEmpty()) {
                            openExternalLink(context, course.youtubeUrl, "Unable to open course")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text(
                        if (isEnrolled) "Continue Learning" else "Enroll Now - ${course.price}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MainHomeContent(
    userName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCourseClick: (NewCourseData) -> Unit,
    onOfferClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    isDarkMode: Boolean = false,
    wishlistCourses: Set<String> = emptySet(),
    onSeeAllClick: () -> Unit = {},
    onWishlistToggle: (NewCourseData) -> Unit = {}
) {
    val filteredList = getNewCoursesList().filter { it.matchesSearchQuery(searchQuery) }
    val featuredCourses = filteredList.take(4)
    val techCourses = filteredList.filter { it.category in listOf("Code", "AI", "Design") }
    val schoolCourses = filteredList.filter { it.isSchoolCourse() }
    val careerCourses = filteredList.filter { it.category in listOf("Business", "Language") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item { WelcomeBanner(userName, isDarkMode = isDarkMode, onOfferClick = onOfferClick) }
        item { SearchBarSection(searchQuery, onSearchQueryChange, isDarkMode = isDarkMode) }
        item { SectionHeader("Explore Categories", isDarkMode = isDarkMode, onSeeAllClick = onSeeAllClick) }
        item { CategoryRow(onCategoryClick, isDarkMode = isDarkMode) }
        if (featuredCourses.isNotEmpty()) {
            item {
                CourseShowcaseSection(
                    title = "Featured For You",
                    subtitle = "Handpicked courses with a richer visual preview",
                    courses = featuredCourses,
                    isDarkMode = isDarkMode,
                    wishlistCourses = wishlistCourses,
                    onSeeAllClick = onSeeAllClick,
                    onCourseClick = onCourseClick,
                    onWishlistToggle = onWishlistToggle
                )
            }
        }
        if (techCourses.isNotEmpty()) {
            item {
                CourseShowcaseSection(
                    title = "Technology & Skills",
                    subtitle = "Code, AI and design courses in a cleaner showcase layout",
                    courses = techCourses.take(6),
                    isDarkMode = isDarkMode,
                    wishlistCourses = wishlistCourses,
                    onSeeAllClick = onSeeAllClick,
                    onCourseClick = onCourseClick,
                    onWishlistToggle = onWishlistToggle
                )
            }
        }
        if (schoolCourses.isNotEmpty()) {
            item {
                CourseShowcaseSection(
                    title = "School Classes",
                    subtitle = "Class-wise study tracks with subject-based previews",
                    courses = schoolCourses.take(8),
                    isDarkMode = isDarkMode,
                    wishlistCourses = wishlistCourses,
                    onSeeAllClick = onSeeAllClick,
                    onCourseClick = onCourseClick,
                    onWishlistToggle = onWishlistToggle
                )
            }
        }
        if (careerCourses.isNotEmpty()) {
            item {
                CourseShowcaseSection(
                    title = "Career & Communication",
                    subtitle = "Speaking, finance and growth courses presented with stronger visuals",
                    courses = careerCourses.take(6),
                    isDarkMode = isDarkMode,
                    wishlistCourses = wishlistCourses,
                    onSeeAllClick = onSeeAllClick,
                    onCourseClick = onCourseClick,
                    onWishlistToggle = onWishlistToggle
                )
            }
        }
        if (featuredCourses.isEmpty() && techCourses.isEmpty() && schoolCourses.isEmpty() && careerCourses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No courses found for this search", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun AllCoursesContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCourseClick: (NewCourseData) -> Unit,
    filterCategory: String? = null,
    activeFilter: CourseViewFilter = CourseViewFilter.All,
    wishlistCourses: Set<String> = emptySet(),
    enrolledCourses: Set<String> = emptySet(),
    isDarkMode: Boolean = false,
    onWishlistToggle: (NewCourseData) -> Unit = {}
) {
    val filteredList = getNewCoursesList().filter { course ->
        val matchesCategory = filterCategory == null || course.category == filterCategory
        val matchesSearch = course.matchesSearchQuery(searchQuery)
        val matchesFilter = when (activeFilter) {
            CourseViewFilter.All -> true
            CourseViewFilter.Wishlist -> wishlistCourses.contains(course.title)
            CourseViewFilter.Enrolled -> enrolledCourses.contains(course.title)
        }
        matchesCategory && matchesSearch && matchesFilter
    }
    val popularCourses = filteredList.filterNot { it.isSchoolCourse() }
    val schoolCourses = filteredList.filter { it.isSchoolCourse() }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchBarSection(searchQuery, onSearchQueryChange, isDarkMode = isDarkMode)
        val sectionTitle = when {
            activeFilter == CourseViewFilter.Wishlist -> "Wishlist Courses"
            activeFilter == CourseViewFilter.Enrolled -> "My Courses"
            filterCategory != null -> "$filterCategory Courses"
            else -> "All Available Courses"
        }
        SectionHeader(sectionTitle, isDarkMode = isDarkMode)
        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No courses found", color = Color.Gray)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                if (popularCourses.isNotEmpty()) {
                    item {
                        Text(
                            "Popular Courses",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF1A237E)
                        )
                    }
                    items(popularCourses) { course ->
                        ModernCourseCard(
                            course = course,
                            onClick = { onCourseClick(course) },
                            isDarkMode = isDarkMode,
                            isWishlisted = wishlistCourses.contains(course.title),
                            onWishlistToggle = { onWishlistToggle(course) }
                        )
                    }
                }
                if (schoolCourses.isNotEmpty()) {
                    item {
                        Text(
                            "School Courses",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF1A237E)
                        )
                    }
                    items(schoolCourses) { course ->
                        ModernCourseCard(
                            course = course,
                            onClick = { onCourseClick(course) },
                            isDarkMode = isDarkMode,
                            isWishlisted = wishlistCourses.contains(course.title),
                            onWishlistToggle = { onWishlistToggle(course) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileContent(
    initialName: String,
    initialEmail: String,
    initialPhone: String,
    userId: String,
    accountName: String,
    onUpdateProfile: (String, String, String) -> Unit,
    onOpenMyCourses: () -> Unit,
    onOpenWishlist: () -> Unit,
    onLogout: () -> Unit,
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    accountEmail: String,
    profileImageUri: Uri?,
    onProfileImageChange: (Uri?) -> Unit,
    downloadedResources: List<String>,
    onClearDownloads: () -> Unit
) {
    val context = LocalContext.current
    var isEditing by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showCloudStorage by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    var phone by remember { mutableStateOf(initialPhone) }
    val profileImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onProfileImageChange(uri)
        }
    }
    val profileBitmap = remember(profileImageUri) {
        profileImageUri?.let { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
            }.getOrNull()
        }
    }
    
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color.White
    val cardBgColor = if (isDarkMode) Color(0xFF1C2435) else Color.White
    val heroStart = if (isDarkMode) Color(0xFF112240) else Color(0xFF173B73)
    val heroEnd = if (isDarkMode) Color(0xFF1D3557) else Color(0xFF3E7BFA)
    val mutedTextColor = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray

    if (showSettings) {
        SettingsScreenWithTabs(
            onClose = { showSettings = false },
            isDarkMode = isDarkMode,
            onDarkModeChange = onDarkModeChange,
            accountEmail = accountEmail,
            downloadedResources = downloadedResources,
            onClearDownloads = onClearDownloads
        )
        return
    }

    if (showCloudStorage) {
        FirebaseStorageManagerScreen(
            userId = userId,
            accountName = accountName,
            accountEmail = accountEmail,
            isDarkMode = isDarkMode,
            onClose = { showCloudStorage = false }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = Brush.linearGradient(colors = listOf(heroStart, heroEnd)))
                        .padding(22.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("My Profile", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(name, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(email, fontSize = 14.sp, color = Color.White.copy(alpha = 0.82f))
                                Text(phone, fontSize = 13.sp, color = Color.White.copy(alpha = 0.74f))
                            }

                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .clickable { profileImagePicker.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (profileBitmap != null) {
                                        Image(
                                            bitmap = profileBitmap.asImageBitmap(),
                                            contentDescription = "Profile Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "Profile Photo Placeholder",
                                            modifier = Modifier.size(46.dp),
                                            tint = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .offset(x = (-2).dp, y = (-2).dp)
                                        .clickable { profileImagePicker.launch("image/*") },
                                    shape = CircleShape,
                                    color = Color.White
                                ) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = "Upload photo",
                                        tint = Color(0xFF173B73),
                                        modifier = Modifier.padding(9.dp).size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ProfileStatCard("12", "Courses", Modifier.weight(1f))
                            ProfileStatCard("08", "Saved", Modifier.weight(1f))
                            ProfileStatCard("24", "Topics", Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { isEditing = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF173B73)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Edit Profile", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { profileImagePicker.launch("image/*") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Change Photo", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (isEditing) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    elevation = CardDefaults.cardElevation(6.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Edit Your Details", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (isDarkMode) Color.White else Color(0xFF1A237E))
                        Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name", color = if (isDarkMode) Color.White else Color.Black) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        unfocusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        focusedBorderColor = Color(0xFF1A237E),
                        unfocusedBorderColor = Color.Gray
                    )
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address", color = if (isDarkMode) Color.White else Color.Black) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        unfocusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        focusedBorderColor = Color(0xFF1A237E),
                        unfocusedBorderColor = Color.Gray
                    )
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number", color = if (isDarkMode) Color.White else Color.Black) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        unfocusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        focusedBorderColor = Color(0xFF1A237E),
                        unfocusedBorderColor = Color.Gray
                    )
                )
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Button(
                    onClick = { 
                        onUpdateProfile(name, email, phone)
                        isEditing = false
                        Toast.makeText(context, "Profile Updated!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A237E))
                ) {
                    Text("Save Profile Changes")
                }
                    }
                }
            }
        }

        if (!isEditing) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Quick Access", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (isDarkMode) Color.White else Color(0xFF1A237E))
                        Text("Manage your learning from one place", fontSize = 13.sp, color = mutedTextColor)
                        Spacer(modifier = Modifier.height(14.dp))
                        ProfileMenuItem(Icons.Default.Book, "My Courses", isDarkMode = isDarkMode) {
                            onOpenMyCourses()
                        }
                        ProfileMenuItem(Icons.Default.Favorite, "Wishlist", isDarkMode = isDarkMode) {
                            onOpenWishlist()
                        }
                        ProfileMenuItem(Icons.Default.CloudUpload, "Cloud Storage", isDarkMode = isDarkMode) {
                            showCloudStorage = true
                        }
                        ProfileMenuItem(Icons.Default.Settings, "Settings", isDarkMode = isDarkMode) {
                            showSettings = true
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Toast.makeText(context, "Logging out...", Toast.LENGTH_SHORT).show()
                            onLogout()
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFD32F2F),
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp).size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Logout", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                Text("Securely sign out from this account", color = Color.White.copy(alpha = 0.84f), fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
        }
    }
}

@Composable
fun ProfileMenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, isDarkMode: Boolean = false, onClick: () -> Unit) {
    val cardColor = if (isDarkMode) Color(0xFF262626) else Color(0xFFF5F5F5)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1A237E)
    val arrowColor = if (isDarkMode) Color(0xFF757575) else Color(0xFF424242)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = arrowColor)
        }
    }
}

@Composable
fun FirebaseStorageManagerScreen(
    userId: String,
    accountName: String,
    accountEmail: String,
    isDarkMode: Boolean = false,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val storage = remember { Firebase.storage }
    val database = remember { Firebase.database.reference.child("uploadRequests") }
    val hasAdminClaim by produceState(initialValue = false, key1 = userId) {
        FirebaseAuth.getInstance().currentUser
            ?.getIdToken(true)
            ?.addOnSuccessListener { tokenResult ->
                val claims = tokenResult.claims
                value = claims["admin"] == true || claims["role"] == "admin"
            }
            ?.addOnFailureListener {
                value = false
            }
    }
    val isAdmin = hasAdminClaim || isConfiguredAdminEmail(accountEmail)
    var noteFiles by remember { mutableStateOf<List<CloudUploadRequest>>(emptyList()) }
    var videoFiles by remember { mutableStateOf<List<CloudUploadRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var statusMessage by remember(isAdmin) {
        mutableStateOf(
            if (isAdmin) {
                "Admin panel ready. You can review user uploads here."
            } else {
                "Upload your files here. Direct access sirf admin ke paas rahega."
            }
        )
    }
    var refreshKey by remember { mutableIntStateOf(0) }

    val notePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            uploadFileToFirebaseStorage(
                context = context,
                storage = storage,
                database = database,
                userId = userId,
                uploaderName = accountName,
                uploaderEmail = accountEmail,
                folder = "notes",
                fileUri = uri,
                onStatus = { statusMessage = it },
                onComplete = { refreshKey++ }
            )
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uploadFileToFirebaseStorage(
                context = context,
                storage = storage,
                database = database,
                userId = userId,
                uploaderName = accountName,
                uploaderEmail = accountEmail,
                folder = "videos",
                fileUri = uri,
                onStatus = { statusMessage = it },
                onComplete = { refreshKey++ }
            )
        }
    }

    LaunchedEffect(userId, refreshKey) {
        isLoading = true
        loadUploadRequests(
            database = database,
            userId = userId,
            isAdmin = isAdmin,
            onSuccess = { notes, videos ->
                noteFiles = notes
                videoFiles = videos
                isLoading = false
            },
            onError = {
                statusMessage = it
                isLoading = false
            }
        )
    }

    val bgColor = if (isDarkMode) Color(0xFF0F1724) else Color(0xFFF6F8FE)
    val cardColor = if (isDarkMode) Color(0xFF182233) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val subColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF667085)

    Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = onClose,
                                    shape = CircleShape,
                                    color = if (isDarkMode) Color(0xFF24324A) else Color(0xFFEAF0FF)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = if (isDarkMode) Color.White else Color(0xFF1A237E),
                                        modifier = Modifier.padding(12.dp).size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(if (isAdmin) "Admin Upload Inbox" else "Upload For Admin", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                                    Text(
                                        if (isAdmin) "Review notes and videos uploaded by users" else "Upload your own notes and videos. Admin will access them from inbox.",
                                        fontSize = 13.sp,
                                        color = subColor
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1A237E).copy(alpha = 0.12f)) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF1A237E), modifier = Modifier.padding(12.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { notePicker.launch(arrayOf("application/pdf", "text/plain", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.NoteAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload Notes")
                            }
                            Button(
                                onClick = { videoPicker.launch("video/*") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F9DFF))
                            ) {
                                Icon(Icons.Default.VideoCall, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload Videos")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(statusMessage, color = subColor, fontSize = 12.sp)
                    }
                }
            }

            item {
                CloudStorageSectionCard(
                    title = "Uploaded Notes",
                    subtitle = if (isAdmin) "Notes submitted for admin review" else "Your uploaded notes sent to admin inbox",
                    assets = noteFiles,
                    isLoading = isLoading,
                    isDarkMode = isDarkMode,
                    accent = Color(0xFF1A73E8),
                    showOpenAction = isAdmin,
                    onDelete = { asset ->
                        deleteUploadRequest(
                            storage = storage,
                            database = database,
                            request = asset,
                            onStatus = { statusMessage = it },
                            onComplete = { refreshKey++ }
                        )
                    },
                    onOpen = { asset -> openExternalLink(context, asset.downloadUrl, "Unable to open file") }
                )
            }

            item {
                CloudStorageSectionCard(
                    title = "Uploaded Videos",
                    subtitle = if (isAdmin) "Videos submitted for admin review" else "Your uploaded videos sent to admin inbox",
                    assets = videoFiles,
                    isLoading = isLoading,
                    isDarkMode = isDarkMode,
                    accent = Color(0xFFE53935),
                    showOpenAction = isAdmin,
                    onDelete = { asset ->
                        deleteUploadRequest(
                            storage = storage,
                            database = database,
                            request = asset,
                            onStatus = { statusMessage = it },
                            onComplete = { refreshKey++ }
                        )
                    },
                    onOpen = { asset -> openExternalLink(context, asset.downloadUrl, "Unable to open file") }
                )
            }
        }
    }
}

@Composable
private fun CloudStorageSectionCard(
    title: String,
    subtitle: String,
    assets: List<CloudUploadRequest>,
    isLoading: Boolean,
    isDarkMode: Boolean,
    accent: Color,
    showOpenAction: Boolean,
    onDelete: (CloudUploadRequest) -> Unit,
    onOpen: (CloudUploadRequest) -> Unit
) {
    val cardColor = if (isDarkMode) Color(0xFF182233) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val subColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF667085)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = textColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = subColor, fontSize = 12.sp)

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (assets.isEmpty()) {
                Text("No files uploaded yet.", color = subColor, fontSize = 13.sp)
            } else {
                assets.forEach { asset ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDarkMode) Color(0xFF223048) else Color(0xFFF6F8FE)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = RoundedCornerShape(14.dp), color = accent.copy(alpha = 0.14f)) {
                                    Icon(
                                        imageVector = if (title.contains("Notes")) Icons.Default.Description else Icons.Default.PlayCircleFilled,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(asset.name, color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        if (showOpenAction) "${asset.uploaderName} • ${asset.uploaderEmail}" else "Sent to admin review • ${asset.status}",
                                        color = subColor,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showOpenAction) {
                                    IconButton(onClick = { onOpen(asset) }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open file", tint = accent)
                                    }
                                }
                                IconButton(onClick = { onDelete(asset) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete file", tint = Color(0xFFD32F2F))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeTopBar(userName: String, onLogout: () -> Unit, isDarkMode: Boolean = false) {
    val context = LocalContext.current
    val titleColor = if (isDarkMode) Color.White else Color(0xFF102A56)
    val subColor = if (isDarkMode) Color(0xFF9FB0C9) else Color(0xFF5E6B84)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Hello, $userName",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor
            )
            Text(
                text = "Keep learning with focused daily practice",
                fontSize = 14.sp,
                color = subColor
            )
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { Toast.makeText(context, "No new updates", Toast.LENGTH_SHORT).show() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isDarkMode) Color(0xFF1C2435) else Color.White.copy(alpha = 0.72f))
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Notifications",
                    tint = if (isDarkMode) Color.White else Color(0xFF1A237E)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onLogout,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isDarkMode) Color(0xFF1C2435) else Color.White.copy(alpha = 0.72f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Logout",
                    tint = if (isDarkMode) Color.White else Color(0xFF1A237E)
                )
            }
        }
    }
}

@Composable
fun WelcomeBanner(userName: String, isDarkMode: Boolean = false, onOfferClick: () -> Unit) {
    val gradientColor1 = if (isDarkMode) Color(0xFF0A1931) else Color(0xFF173B73)
    val gradientColor2 = if (isDarkMode) Color(0xFF1F4068) else Color(0xFF1E88E5)
    val gradientColor3 = if (isDarkMode) Color(0xFF3A506B) else Color(0xFF7CB9FF)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(190.dp)
            .clickable { onOfferClick() },
        shape = RoundedCornerShape(30.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(gradientColor1, gradientColor2, gradientColor3)
                    )
                )
                .padding(22.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 18.dp, y = 20.dp)
                    .size(130.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
            )
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        "Learning Streak Active",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Hey $userName!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Discover fresh subjects, board prep,\nand career courses in one place.", color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier.clickable { onOfferClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Open learning hub", color = Color(0xFF173B73), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF173B73), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SearchBarSection(searchQuery: String, onSearchQueryChange: (String) -> Unit, isDarkMode: Boolean = false) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search course, class, subject, chapter...", color = Color.Gray) },
        leadingIcon = {
            IconButton(
                onClick = {
                    onSearchQueryChange(searchQuery.trim())
                    focusManager.clearFocus()
                }
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF1A237E))
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSearchQueryChange(searchQuery.trim())
                focusManager.clearFocus()
            }
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = if (isDarkMode) Color.White else Color.Black,
            unfocusedTextColor = if (isDarkMode) Color.White else Color.Black,
            unfocusedContainerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White,
            focusedContainerColor = if (isDarkMode) Color(0xFF1C2435) else Color.White,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color(0xFF1A237E)
        ),
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = Color(0xFF1A237E))
                }
            }
        }
    )
}

@Composable
fun SectionHeader(title: String, isDarkMode: Boolean = false, onSeeAllClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDarkMode) Color.White else Color.Black
            )
            Text(
                text = when {
                    title.contains("School") -> "Class-wise study packs and board prep"
                    title.contains("Technology") -> "Coding, AI, design, and practical skills"
                    title.contains("Career") -> "Communication, finance, and growth-focused learning"
                    title.contains("Featured") -> "Best picks based on the latest course catalog"
                    else -> "Trending, skill-based and career-ready learning"
                },
                fontSize = 12.sp,
                color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray
            )
        }
        TextButton(
            onClick = {
                if (onSeeAllClick != null) {
                    onSeeAllClick()
                } else {
                    Toast.makeText(context, "Showing all $title", Toast.LENGTH_SHORT).show()
                }
            }
        ) {
            Text("See All", fontSize = 14.sp, color = Color(0xFF1A237E), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CategoryRow(onCategoryClick: (String) -> Unit, isDarkMode: Boolean = false) {
    val items = listOf(
        Triple("Design", Icons.Default.Palette, Color(0xFFFF7A59)),
        Triple("Code", Icons.Default.Terminal, Color(0xFF3D7DFF)),
        Triple("Business", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF18A57A)),
        Triple("AI", Icons.Default.AutoAwesome, Color(0xFF8F56FF)),
        Triple("Class 6", Icons.Default.School, Color(0xFF2B8CFF)),
        Triple("Class 7", Icons.Default.Book, Color(0xFF00A6A6)),
        Triple("Class 8", Icons.AutoMirrored.Filled.MenuBook, Color(0xFFFF8A3D)),
        Triple("Class 9", Icons.Default.Calculate, Color(0xFF6C63FF)),
        Triple("Class 10", Icons.Default.EditNote, Color(0xFFE94F7A)),
        Triple("Class 11", Icons.Default.Biotech, Color(0xFF18B368)),
        Triple("Class 12", Icons.Default.Science, Color(0xFF0F9DFF))
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items) { item ->
            Card(
                modifier = Modifier
                    .clickable { onCategoryClick(item.first) }
                    .width(148.dp)
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDarkMode) Color(0xFF172131) else Color.White),
                elevation = CardDefaults.cardElevation(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        lerp(item.third, Color(0xFF0F1B2D), if (isDarkMode) 0.45f else 0.08f),
                                        lerp(item.third, Color.White, if (isDarkMode) 0.12f else 0.55f)
                                    )
                                )
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 16.dp, end = 16.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (isDarkMode) 0.12f else 0.25f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp, bottom = 18.dp)
                                .size(62.dp)
                                .shadow(16.dp, RoundedCornerShape(22.dp))
                                .graphicsLayer {
                                    rotationZ = -14f
                                    shadowElevation = 20f
                                }
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = if (isDarkMode) 0.12f else 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.second,
                                contentDescription = item.first,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = item.first,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDarkMode) Color.White else Color(0xFF10203A)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                item.first.startsWith("Class") -> "School study pack"
                                item.first == "Code" -> "Build practical apps"
                                item.first == "AI" -> "Learn smart tools"
                                item.first == "Business" -> "Career-ready topics"
                                else -> "Creative skill tracks"
                            },
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF6A7488)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModernCourseCard(
    course: NewCourseData,
    onClick: () -> Unit,
    isDarkMode: Boolean = false,
    isWishlisted: Boolean = false,
    onWishlistToggle: () -> Unit = {}
) {
    val context = LocalContext.current
    val cardBgColor = if (isDarkMode) Color(0xFF182235) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val mutedColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF6A7488)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(10.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            CourseArtwork(
                course = course,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clickable {
                        val url = course.youtubeUrl
                        if (!url.isNullOrEmpty()) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onClick()
                            }
                        } else {
                            onClick()
                        }
                    }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(course.title, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, maxLines = 2, color = textColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "By ${course.instructor}",
                        color = mutedColor,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = course.courseIconColor.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
                        ) {
                            Text(
                                course.category,
                                color = course.courseIconColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(course.price, color = Color(0xFF1A237E), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }

                Surface(
                    onClick = onWishlistToggle,
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDarkMode) Color(0xFF24324A) else Color(0xFFF3F6FF)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.BookmarkAdd,
                        contentDescription = "Wishlist",
                        tint = if (isWishlisted) Color(0xFFE53935) else Color(0xFF1A237E),
                        modifier = Modifier.padding(12.dp).size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(course.syllabus.take(4)) { topic ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDarkMode) Color(0xFF223048) else Color(0xFFF2F6FF)
                    ) {
                        Text(
                            text = topic,
                            color = if (isDarkMode) Color.White else Color(0xFF1A237E),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${course.syllabus.size} topics included",
                    color = mutedColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Open course",
                    color = course.courseIconColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LearningSpotlightBanner(
    isDarkMode: Boolean,
    highlightedCount: Int
) {
    val titleColor = Color.White
    val subtitleColor = Color.White.copy(alpha = 0.82f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = if (isDarkMode) {
                            listOf(Color(0xFF102038), Color(0xFF1B4584), Color(0xFF2F77D4))
                        } else {
                            listOf(Color(0xFF16345F), Color(0xFF2562C7), Color(0xFF67A4FF))
                        }
                    )
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("3D Course Spotlight", color = titleColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "$highlightedCount courses now show richer visual cards so browsing feels cleaner and faster.",
                    color = subtitleColor,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpotlightTag("Premium cards")
                    SpotlightTag("Topic chips")
                    SpotlightTag("Quick open")
                }
            }
        }
    }
}

@Composable
private fun SpotlightTag(label: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun CourseShowcaseSection(
    title: String,
    subtitle: String,
    courses: List<NewCourseData>,
    isDarkMode: Boolean,
    wishlistCourses: Set<String>,
    onSeeAllClick: () -> Unit = {},
    onCourseClick: (NewCourseData) -> Unit,
    onWishlistToggle: (NewCourseData) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title, isDarkMode = isDarkMode, onSeeAllClick = onSeeAllClick)
        Text(
            text = subtitle,
            modifier = Modifier.padding(horizontal = 20.dp),
            color = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF6A7488),
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(courses) { course ->
                ShowcaseCourseCard(
                    course = course,
                    onClick = { onCourseClick(course) },
                    isDarkMode = isDarkMode,
                    isWishlisted = wishlistCourses.contains(course.title),
                    onWishlistToggle = { onWishlistToggle(course) }
                )
            }
        }
    }
}

@Composable
fun ShowcaseCourseCard(
    course: NewCourseData,
    onClick: () -> Unit,
    isDarkMode: Boolean,
    isWishlisted: Boolean,
    onWishlistToggle: () -> Unit
) {
    val textColor = if (isDarkMode) Color.White else Color(0xFF10203A)
    val mutedColor = if (isDarkMode) Color(0xFFB8C4D6) else Color(0xFF6A7488)
    Card(
        modifier = Modifier
            .width(286.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkMode) Color(0xFF172131) else Color.White
        ),
        elevation = CardDefaults.cardElevation(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            CourseArtwork(
                course = course,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(course.title, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(course.instructor, color = mutedColor, fontSize = 12.sp)
                }
                Surface(
                    onClick = onWishlistToggle,
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDarkMode) Color(0xFF223048) else Color(0xFFF2F6FF)
                ) {
                    Icon(
                        imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.BookmarkBorder,
                        contentDescription = "Wishlist",
                        tint = if (isWishlisted) Color(0xFFE53935) else course.courseIconColor,
                        modifier = Modifier.padding(10.dp).size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = course.courseIconColor.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
                ) {
                    Text(
                        text = course.category,
                        color = course.courseIconColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
                Text(course.price, color = Color(0xFF1A237E), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun CourseArtwork(
    course: NewCourseData,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val gradientStart = lerp(course.courseIconColor, Color(0xFF0F1B2D), if (isDarkMode) 0.45f else 0.18f)
    val gradientEnd = lerp(course.courseIconColor, Color.White, if (isDarkMode) 0.12f else 0.55f)
    val accent = lerp(course.courseIconColor, Color.White, if (isDarkMode) 0.28f else 0.5f)
    val glassColor = if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(gradientStart, gradientEnd)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-18).dp, y = 18.dp)
                .size(92.dp)
                .shadow(22.dp, CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), accent.copy(alpha = 0.35f))
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 18.dp, y = (-16).dp)
                .size(72.dp)
                .shadow(18.dp, CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.92f), course.courseIconColor.copy(alpha = 0.18f))
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-28).dp, y = 6.dp)
                .size(width = 108.dp, height = 108.dp)
                .graphicsLayer {
                    rotationZ = -18f
                    shadowElevation = 28f
                }
                .clip(RoundedCornerShape(28.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(glassColor, Color.White.copy(alpha = if (isDarkMode) 0.04f else 0.16f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = if (isDarkMode) 0.12f else 0.22f)
                ) {
                    Text(
                        text = course.category,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = if (isDarkMode) 0.10f else 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = course.courseIcon ?: Icons.Default.PlayCircleFilled,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${course.syllabus.size} topics",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = if (isDarkMode) 0.14f else 0.24f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            text = course.syllabus.firstOrNull() ?: "Smart practice",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = course.syllabus.drop(1).firstOrNull() ?: "Course preview",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    text = "Tap to explore",
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SettingsScreenWithTabs(
    onClose: () -> Unit,
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    accountEmail: String,
    downloadedResources: List<String>,
    onClearDownloads: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(-1) }
    val tabTitles = listOf("General", "Account", "Notifications", "Download", "Language", "Purchases", "Memberships", "Privacy", "Help", "About")
    val tabIcons = listOf(
        Icons.Default.Tune,
        Icons.Default.Person,
        Icons.Default.Notifications,
        Icons.Default.Download,
        Icons.Default.Translate,
        Icons.Default.ReceiptLong,
        Icons.Default.WorkspacePremium,
        Icons.Default.Security,
        Icons.Default.SupportAgent,
        Icons.Default.Info
    )
    
    val bgColor = if (isDarkMode) Color(0xFF0F1724) else Color(0xFFF6F8FE)
    val textColor = if (isDarkMode) Color.White else Color.Black
    val cardColor = if (isDarkMode) Color(0xFF182233) else Color.White
    val headerCardColor = if (isDarkMode) Color(0xFF172132) else Color.White
    val buttonBgColor = if (isDarkMode) Color(0xFF1976D2) else Color(0xFF1A237E)
    val tabBtnColor = if (isDarkMode) Color(0xFF1C2435) else Color.White
    val tabTextColor = if (isDarkMode) Color.White else Color(0xFF1A237E)
    
    if (selectedTab == -1) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgColor
        ) {
            Column {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = headerCardColor),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = onClose,
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF24324A) else Color(0xFFEAF0FF)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (isDarkMode) Color.White else Color(0xFF1A237E),
                                    modifier = Modifier.padding(12.dp).size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Settings", color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
                                Text("Update your app experience", color = if (isDarkMode) Color(0xFF9FB0C9) else Color(0xFF65728B), fontSize = 13.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "Manage account, notifications, downloads, privacy, support, and personalization from this dashboard.",
                            color = if (isDarkMode) Color(0xFFB7C5DA) else Color(0xFF667085),
                            lineHeight = 20.sp
                        )
                    }
                }
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(tabTitles.size) { index ->
                        Surface(
                            onClick = { selectedTab = index },
                            modifier = Modifier
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = tabBtnColor,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = CircleShape, color = Color(0xFF1A237E).copy(alpha = 0.12f)) {
                                        Icon(
                                            tabIcons[index],
                                            contentDescription = tabTitles[index],
                                            tint = Color(0xFF1A237E),
                                            modifier = Modifier.padding(12.dp).size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            tabTitles[index],
                                            color = tabTextColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        )
                                        Text(
                                            text = when (tabTitles[index]) {
                                                "General" -> "Theme and app basics"
                                                "Account" -> "Password and email settings"
                                                "Notifications" -> "Alert preferences"
                                                "Download" -> "Offline resources"
                                                "Language" -> "App language preferences"
                                                "Purchases" -> "Order and payment history"
                                                "Memberships" -> "Premium plan details"
                                                "Privacy" -> "Security and sharing controls"
                                                "Help" -> "Support and FAQ"
                                                else -> "Version and product details"
                                            },
                                            color = if (isDarkMode) Color(0xFF9BA8C3) else Color.Gray,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open", tint = tabTextColor)
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgColor
        ) {
            Column {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = headerCardColor),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { selectedTab = -1 },
                            shape = CircleShape,
                            color = if (isDarkMode) Color(0xFF24324A) else Color(0xFFEAF0FF)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (isDarkMode) Color.White else Color(0xFF1A237E),
                                modifier = Modifier.padding(12.dp).size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(tabTitles[selectedTab], color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                            Text("Detailed controls and preferences", color = if (isDarkMode) Color(0xFF9FB0C9) else Color(0xFF667085), fontSize = 13.sp)
                        }
                    }
                }
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        when (selectedTab) {
                            0 -> GeneralSettingsTab(isDarkMode = isDarkMode, onDarkModeChange = onDarkModeChange, bgColor = bgColor, textColor = textColor, cardColor = cardColor, buttonBgColor = buttonBgColor)
                            1 -> AccountSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor, buttonBgColor = buttonBgColor, accountEmail = accountEmail)
                            2 -> NotificationSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor)
                            3 -> DownloadSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor, buttonBgColor = buttonBgColor, downloadedResources = downloadedResources, onClearDownloads = onClearDownloads)
                            4 -> LanguageSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor)
                            5 -> PurchasesSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor)
                            6 -> MembershipsHistoryTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor, buttonBgColor = buttonBgColor)
                            7 -> PrivacySettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor)
                            8 -> HelpSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor, buttonBgColor = buttonBgColor)
                            9 -> AboutSettingsTab(isDarkMode = isDarkMode, textColor = textColor, cardColor = cardColor)
                        }
                    }
                    item { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
fun GeneralSettingsTab(
    isDarkMode: Boolean = false,
    onDarkModeChange: (Boolean) -> Unit = {},
    bgColor: Color = Color.White,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White,
    buttonBgColor: Color = Color(0xFF1A237E)
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("General Settings", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Dark Mode", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                    Text("Enable dark theme for the app", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                }
                Switch(checked = isDarkMode, onCheckedChange = { onDarkModeChange(it) })
            }
        }
    }
}

@Composable
fun AccountSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White,
    buttonBgColor: Color = Color(0xFF1A237E),
    accountEmail: String
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Account Settings", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Email Address", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textColor)
                Text(accountEmail, fontSize = 16.sp, color = Color(0xFF1A237E), fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = if (isDarkMode) Color(0xFF424242) else Color.LightGray)
                Spacer(Modifier.height(16.dp))
                Text("Password", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textColor)
                Text("••••••••", fontSize = 16.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        Button(
            onClick = {
                FirebaseAuth.getInstance().sendPasswordResetEmail(accountEmail)
                    .addOnCompleteListener { task ->
                        Toast.makeText(
                            context,
                            if (task.isSuccessful) "Password reset email sent to $accountEmail" else "Unable to send reset email",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)
        ) {
            Text("Change Password", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun NotificationSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White
) {
    var push by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Notification Settings", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        // Push Notifications Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Push Notifications", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                    Text("Receive push notifications", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                }
                Switch(checked = push, onCheckedChange = { push = it })
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        // Email Notifications Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Email Notifications", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                    Text("Receive email updates", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                }
                Switch(checked = email, onCheckedChange = { email = it })
            }
        }
    }
}

@Composable
fun DownloadSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White,
    buttonBgColor: Color = Color(0xFF1A237E),
    downloadedResources: List<String>,
    onClearDownloads: () -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Downloads", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Downloaded Content", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                if (downloadedResources.isEmpty()) {
                    Text("No offline content available", fontSize = 14.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, modifier = Modifier.padding(top = 8.dp))
                } else {
                    downloadedResources.forEachIndexed { index, item ->
                        Text(item, fontSize = 14.sp, color = Color(0xFF1A237E), modifier = Modifier.padding(top = if (index == 0) 8.dp else 4.dp))
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    onClearDownloads()
                    Toast.makeText(context, "Offline downloads cleared", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)) {
                    Text("Clear Downloads")
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White
) {
    var selectedLanguage by remember { mutableStateOf("English") }
    val languages = listOf("English", "Hindi", "Spanish", "French", "German")
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Select Language", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        languages.forEach { language ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clickable { selectedLanguage = language },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedLanguage == language) (if (isDarkMode) Color(0xFF1976D2) else Color(0xFFE8EAF6)) else cardColor
                ),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(language, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                    if (selectedLanguage == language) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = Color(0xFF1A237E))
                    }
                }
            }
        }
    }
}

@Composable
fun PurchasesSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Purchase History", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Mastering Jetpack Compose", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                Text("Price: ₹599 | Date: 15 Mar 2026", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, modifier = Modifier.padding(top = 4.dp))
                
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = if (isDarkMode) Color(0xFF424242) else Color.LightGray)
                Spacer(Modifier.height(12.dp))
                
                Text("Digital Marketing Mastery", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                Text("Price: ₹399 | Date: 10 Mar 2026", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun MembershipsHistoryTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White,
    buttonBgColor: Color = Color(0xFF1A237E)
) {
    var showBenefits by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Memberships", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Current Plan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1A237E))
                Text("Premium Membership", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textColor, modifier = Modifier.padding(top = 8.dp))
                Text("Valid until: 30 June 2026", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, modifier = Modifier.padding(top = 4.dp))
                
                Spacer(Modifier.height(16.dp))
                Button(onClick = { showBenefits = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)) {
                    Text("View Benefits")
                }
            }
        }
    }
    if (showBenefits) {
        AlertDialog(
            onDismissRequest = { showBenefits = false },
            title = { Text("Premium Benefits") },
            text = { Text("Unlimited course access, downloadable study notes, weekly live classes, and priority support.") },
            confirmButton = {
                TextButton(onClick = { showBenefits = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun PrivacySettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White
) {
    var shareData by remember { mutableStateOf(false) }
    var analytics by remember { mutableStateOf(true) }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Privacy & Security", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Share Anonymous Data", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textColor)
                        Text("Help improve the app", fontSize = 11.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                    }
                    Switch(checked = shareData, onCheckedChange = { shareData = it })
                }
                
                HorizontalDivider(color = if (isDarkMode) Color(0xFF424242) else Color.LightGray)
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Analytics & Tracking", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textColor)
                        Text("Enable usage analytics", fontSize = 11.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                    }
                    Switch(checked = analytics, onCheckedChange = { analytics = it })
                }
            }
        }
    }
}

@Composable
fun HelpSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White,
    buttonBgColor: Color = Color(0xFF1A237E)
) {
    val context = LocalContext.current
    var showFaq by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    val chatMessages = remember {
        mutableStateListOf(
            AiSupportMessage(
                id = "welcome",
                text = "Hello. I am your study support assistant. Ask me about login, courses, notes, downloads, quiz results, or app settings.",
                isUser = false
            )
        )
    }
    val suggestionPrompts = listOf(
        "How do I reset my password?",
        "How do I open my courses?",
        "How do I download notes?",
        "Why is a video not opening?"
    )
    val mutedColor = if (isDarkMode) Color(0xFFB8C1D1) else Color(0xFF667085)
    val userBubble = if (isDarkMode) Color(0xFF1A56DB) else Color(0xFF165DFF)
    val botBubble = if (isDarkMode) Color(0xFF202938) else Color(0xFFF5F7FB)

    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return
        chatMessages.add(
            AiSupportMessage(
                id = "user_${System.currentTimeMillis()}",
                text = trimmed,
                isUser = true
            )
        )
        chatMessages.add(
            AiSupportMessage(
                id = "bot_${System.currentTimeMillis()}",
                text = generateHelpBotReply(trimmed),
                isUser = false
            )
        )
        chatInput = ""
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Help & Support", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(8.dp))
        Text(
            "Use the assistant for quick help, or contact the support team if you need direct assistance.",
            fontSize = 13.sp,
            color = mutedColor
        )
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Button(
                    onClick = { sendChatMessage("I need help with the app.") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)
                ) {
                    Text("Open AI Help Chat")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { showFaq = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)) {
                    Text("FAQ")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {
                    openEmail(context, "support.educationhub@gmail.com", "Education Hub Support Request")
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)) {
                    Text("Contact Support")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {
                    openEmail(context, "support.educationhub@gmail.com", "Education Hub Bug Report")
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)) {
                    Text("Report Issue")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = buttonBgColor.copy(alpha = 0.12f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = "AI assistant",
                            tint = buttonBgColor,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column {
                        Text("AI Support Assistant", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                        Text("Get quick answers inside the app", fontSize = 12.sp, color = mutedColor)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestionPrompts) { prompt ->
                        AssistChip(
                            onClick = { sendChatMessage(prompt) },
                            label = { Text(prompt, maxLines = 1) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDarkMode) Color(0xFF131A24) else Color(0xFFF8FAFC)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(chatMessages, key = { it.id }) { message ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (message.isUser) userBubble else botBubble
                                ) {
                                    Text(
                                        text = message.text,
                                        color = if (message.isUser) Color.White else textColor,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask about login, notes, quiz, or courses") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                    Button(
                        onClick = { sendChatMessage(chatInput) },
                        enabled = chatInput.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBgColor)
                    ) {
                        Text("Send")
                    }
                }
            }
        }
    }
    if (showFaq) {
        AlertDialog(
            onDismissRequest = { showFaq = false },
            title = { Text("FAQ") },
            text = {
                Text("1. Login issue? Use Forgot Password from the login screen.\n2. Video not opening? Check your internet connection and try again.\n3. To save notes offline, open the Notes tab and use the download action.\n4. To view enrolled courses, open Profile and tap My Courses.")
            },
            confirmButton = {
                TextButton(onClick = { showFaq = false }) {
                    Text("Close")
                }
            }
        )
    }
}

private data class AiSupportMessage(
    val id: String,
    val text: String,
    val isUser: Boolean
)

private fun generateHelpBotReply(query: String): String {
    val lower = query.lowercase()
    return when {
        "password" in lower || "reset" in lower || "login" in lower -> {
            "If you cannot log in, use the Forgot Password option on the login screen. Enter your registered email address and follow the reset link sent to your inbox."
        }
        "sign up" in lower || "signup" in lower || "account" in lower -> {
            "To create an account, switch to Sign Up on the login screen, enter your full name, email address, and password, then continue into the app."
        }
        "course" in lower || "my courses" in lower || "enroll" in lower -> {
            "Open the Courses tab to browse content. If you enroll in a course, you can later find it in Profile under My Courses."
        }
        "wishlist" in lower -> {
            "You can save a course to your wishlist from the course cards. Open Profile and tap Wishlist to review saved items."
        }
        "note" in lower || "pdf" in lower || "download" in lower -> {
            "Go to the Notes tab to open study notes. Use the download action on a note card to keep it in your downloaded resources."
        }
        "video" in lower || "live" in lower || "class" in lower -> {
            "Open the Live tab for study videos and live classes. If a video does not open, check your internet connection and try the link again."
        }
        "quiz" in lower || "result" in lower || "score" in lower -> {
            "Use the Quiz tab to attempt subject quizzes. Your latest attempts appear in the Result tab with subject-wise performance details."
        }
        "profile" in lower || "photo" in lower || "settings" in lower -> {
            "Open the Profile tab to update your details, choose a profile photo, access settings, view downloads, and manage your learning account."
        }
        "dark mode" in lower || "theme" in lower -> {
            "You can enable dark mode from Profile > Settings > General. The app theme will update across the experience."
        }
        "support" in lower || "issue" in lower || "bug" in lower -> {
            "If the assistant does not solve your issue, use Contact Support or Report Issue in this Help section to reach the support team directly."
        }
        else -> {
            "I can help with login, signup, password reset, courses, wishlist, notes, videos, quizzes, results, profile, settings, and downloads. Try asking a more specific question."
        }
    }
}

@Composable
fun AboutSettingsTab(
    isDarkMode: Boolean = false,
    textColor: Color = Color.Black,
    cardColor: Color = Color.White
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("About", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = textColor)
        Spacer(Modifier.height(24.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Education Hub", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1A237E))
                
                Spacer(Modifier.height(12.dp))
                Text("Version: 1.0.0", fontSize = 14.sp, color = textColor)
                Text("Build: 2026.03", fontSize = 14.sp, color = textColor, modifier = Modifier.padding(top = 4.dp))
                
                Spacer(Modifier.height(16.dp))
                Text("A comprehensive learning platform for professional development.", fontSize = 13.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray)
                
                Spacer(Modifier.height(16.dp))
                Text("© 2026 Education Hub. All rights reserved.", fontSize = 12.sp, color = if (isDarkMode) Color(0xFFB0B0B0) else Color.Gray, fontWeight = FontWeight.Bold)
            }
        }
    }
}

enum class CourseViewFilter {
    All,
    Wishlist,
    Enrolled
}

private data class QuizItem(
    val subject: String,
    val title: String,
    val question: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String
)

private fun sampleQuizList() = listOf(
    QuizItem(
        subject = "Code",
        title = "Kotlin Basics Quiz",
        question = "Which keyword is used to declare an immutable variable in Kotlin?",
        options = listOf("var", "val", "let", "const"),
        correctAnswer = "val",
        explanation = "`val` immutable reference create karta hai."
    ),
    QuizItem(
        subject = "Code",
        title = "Compose Layouts Test",
        question = "Jetpack Compose me vertical items stack karne ke liye kaunsa layout use hota hai?",
        options = listOf("Row", "Box", "Column", "Stack"),
        correctAnswer = "Column",
        explanation = "`Column` vertical arrangement ke liye use hota hai."
    ),
    QuizItem(
        subject = "Code",
        title = "Advanced Java Quiz",
        question = "OOP ka kaunsa concept data aur methods ko ek saath bind karta hai?",
        options = listOf("Inheritance", "Encapsulation", "Polymorphism", "Abstraction"),
        correctAnswer = "Encapsulation",
        explanation = "Encapsulation data aur behavior ko single unit me pack karta hai."
    ),
    QuizItem(
        subject = "Maths",
        title = "Class 10 Maths Quiz",
        question = "Quadratic equation ka standard form kya hota hai?",
        options = listOf("ax + b = 0", "ax2 + bx + c = 0", "a/b + c = 0", "x + y = z"),
        correctAnswer = "ax2 + bx + c = 0",
        explanation = "Quadratic equation degree 2 hoti hai aur standard form `ax2 + bx + c = 0` hoti hai."
    ),
    QuizItem(
        subject = "Science",
        title = "Physics Basics Quiz",
        question = "SI unit of force kya hota hai?",
        options = listOf("Joule", "Pascal", "Newton", "Watt"),
        correctAnswer = "Newton",
        explanation = "Force ka SI unit Newton hota hai."
    ),
    QuizItem(
        subject = "English",
        title = "Grammar Quiz",
        question = "Which sentence is in present continuous tense?",
        options = listOf("She writes a letter.", "She is writing a letter.", "She wrote a letter.", "She has written a letter."),
        correctAnswer = "She is writing a letter.",
        explanation = "Present continuous me `is/am/are + verb-ing` use hota hai."
    ),
    QuizItem(
        subject = "AI",
        title = "Machine Learning Quiz",
        question = "Supervised learning me model kis cheez se seekhta hai?",
        options = listOf("Unlabeled data", "Only images", "Labeled data", "Audio files"),
        correctAnswer = "Labeled data",
        explanation = "Supervised learning labeled examples par train hota hai."
    ),
    QuizItem(
        subject = "Social Science",
        title = "History Quiz",
        question = "The French Revolution kis year me start hui thi?",
        options = listOf("1776", "1789", "1815", "1857"),
        correctAnswer = "1789",
        explanation = "French Revolution 1789 me start hui thi."
    )
)

private fun Set<String>.toggle(value: String): Set<String> =
    if (contains(value)) this - value else this + value

private fun NewCourseData.isSchoolCourse(): Boolean = category.startsWith("Class ")

private fun NewCourseData.matchesSearchQuery(query: String): Boolean {
    if (query.isBlank()) return true
    return title.contains(query, ignoreCase = true) ||
        category.contains(query, ignoreCase = true) ||
        instructor.contains(query, ignoreCase = true) ||
        syllabus.any { it.contains(query, ignoreCase = true) }
}

private fun openExternalLink(context: android.content.Context, url: String, fallbackMessage: String) {
    if (url.isBlank()) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }
}

private fun openEmail(context: android.content.Context, email: String, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:$email".toUri()
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
    }
}

private fun youtubeSearchUrl(query: String): String =
    "https://www.youtube.com/results?search_query=${Uri.encode(query)}"

private fun expandedSubjectCourses() = listOf(
    NewCourseData(
        "Data Science Starter Path",
        "Aarav Mehta",
        "FREE",
        "AI",
        listOf("Python for Data Analysis", "Statistics Basics", "NumPy", "Pandas", "Data Visualization"),
        youtubeSearchUrl("Data Science Starter Path course"),
        null,
        Icons.Default.Insights,
        Color(0xFF26C6DA)
    ),
    NewCourseData(
        "Spoken English & Communication",
        "Riya Sharma",
        "FREE",
        "Language",
        listOf("Daily Conversation", "Grammar Practice", "Vocabulary Building", "Interview Speaking", "Pronunciation"),
        youtubeSearchUrl("Spoken English communication course"),
        null,
        Icons.Default.RecordVoiceOver,
        Color(0xFF8E24AA)
    ),
    NewCourseData(
        "Full Stack Web Development",
        "Nikhil Verma",
        "Rs 699",
        "Code",
        listOf("HTML & CSS", "JavaScript", "React Basics", "Node.js", "MongoDB"),
        youtubeSearchUrl("Full stack web development course"),
        null,
        Icons.Default.Web,
        Color(0xFF1E88E5)
    ),
    NewCourseData(
        "Personal Finance & Investing",
        "Karan Malhotra",
        "Rs 299",
        "Business",
        listOf("Budgeting", "Mutual Funds", "Stock Market Basics", "Savings Strategy", "Financial Goals"),
        youtubeSearchUrl("Personal finance and investing course"),
        null,
        Icons.Default.AccountBalanceWallet,
        Color(0xFF43A047)
    ),
    NewCourseData(
        "Class 8 English Grammar Booster",
        "School Faculty",
        "FREE",
        "Class 8",
        listOf("Tenses", "Voice Change", "Narration", "Vocabulary", "Writing Skills"),
        youtubeSearchUrl("Class 8 English grammar course"),
        null,
        Icons.Default.Translate,
        Color(0xFF5E35B1)
    ),
    NewCourseData(
        "Class 10 Mathematics Crash Course",
        "Board Experts",
        "Rs 249",
        "Class 10",
        listOf("Quadratic Equations", "Triangles", "Coordinate Geometry", "Probability", "Surface Areas and Volumes"),
        youtubeSearchUrl("Class 10 mathematics crash course"),
        null,
        Icons.Default.Functions,
        Color(0xFFEF6C00)
    ),
    NewCourseData(
        "Class 10 Science Revision",
        "Board Experts",
        "Rs 249",
        "Class 10",
        listOf("Chemical Reactions", "Light Reflection", "Heredity", "Our Environment", "Practicals Prep"),
        youtubeSearchUrl("Class 10 science revision course"),
        null,
        Icons.Default.Science,
        Color(0xFF26A69A)
    ),
    NewCourseData(
        "Class 12 Physics Numericals",
        "IIT Faculty",
        "Rs 399",
        "Class 12",
        listOf("Electrostatics", "Current Electricity", "Magnetism", "Wave Optics", "Modern Physics"),
        youtubeSearchUrl("Class 12 physics numericals course"),
        null,
        Icons.Default.Bolt,
        Color(0xFF3949AB)
    ),
    NewCourseData(
        "Class 12 Chemistry Complete Revision",
        "IIT Faculty",
        "Rs 399",
        "Class 12",
        listOf("Physical Chemistry", "Organic Reactions", "Coordination Compounds", "Biomolecules", "Mock Papers"),
        youtubeSearchUrl("Class 12 chemistry revision course"),
        null,
        Icons.Default.Science,
        Color(0xFFD81B60)
    )
) + schoolSubjectCourses()

private fun schoolSubjectCourses() = listOf(
    NewCourseData(
        "Class 6 Maths Complete",
        "School Faculty",
        "FREE",
        "Class 6",
        listOf("Whole Numbers", "Fractions", "Decimals", "Ratio", "Geometry Basics", "Mensuration"),
        youtubeSearchUrl("Class 6 foundation full course"),
        null,
        Icons.Default.Calculate,
        Color(0xFF1E88E5)
    ),
    NewCourseData(
        "Class 6 Science Explorer",
        "School Faculty",
        "FREE",
        "Class 6",
        listOf("Food and Nutrition", "Sorting Materials", "Motion", "Living Organisms", "Electricity Basics", "Water"),
        youtubeSearchUrl("Class 7 full syllabus course"),
        null,
        Icons.Default.Science,
        Color(0xFF26A69A)
    ),
    NewCourseData(
        "Class 7 Maths Problem Solving",
        "School Faculty",
        "FREE",
        "Class 7",
        listOf("Integers", "Fractions and Decimals", "Simple Equations", "Lines and Angles", "Perimeter and Area", "Data Handling"),
        youtubeSearchUrl("Class 8 full syllabus course"),
        null,
        Icons.Default.Calculate,
        Color(0xFF7E57C2)
    ),
    NewCourseData(
        "Class 7 Science Concepts",
        "School Faculty",
        "FREE",
        "Class 7",
        listOf("Nutrition in Plants", "Heat", "Acids and Bases", "Respiration", "Transportation in Animals", "Electric Current"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        null,
        Icons.Default.Science,
        Color(0xFF26A69A)
    ),
    NewCourseData(
        "Class 8 Maths Mastery",
        "School Faculty",
        "FREE",
        "Class 8",
        listOf("Rational Numbers", "Linear Equations", "Understanding Quadrilaterals", "Practical Geometry", "Mensuration", "Exponents"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.Functions,
        Color(0xFF5E35B1)
    ),
    NewCourseData(
        "Class 8 Science Mastery",
        "School Faculty",
        "FREE",
        "Class 8",
        listOf("Crop Production", "Microorganisms", "Coal and Petroleum", "Combustion", "Conservation of Plants", "Reproduction"),
        youtubeSearchUrl("Class 11 stream builder full course"),
        null,
        Icons.Default.Science,
        Color(0xFF00897B)
    ),
    NewCourseData(
        "Class 9 Mathematics Full Syllabus",
        "Board Faculty",
        "Rs 199",
        "Class 9",
        listOf("Number Systems", "Polynomials", "Coordinate Geometry", "Linear Equations", "Triangles", "Statistics"),
        youtubeSearchUrl("Class 12 board mastery full course"),
        null,
        Icons.Default.Calculate,
        Color(0xFFFB8C00)
    ),
    NewCourseData(
        "Class 9 Science Full Syllabus",
        "Board Faculty",
        "Rs 199",
        "Class 9",
        listOf("Matter in Our Surroundings", "Atoms and Molecules", "Motion", "Force and Laws", "Tissues", "Natural Resources"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        null,
        Icons.Default.Science,
        Color(0xFF26A69A)
    ),
    NewCourseData(
        "Class 9 Social Science Complete",
        "Board Faculty",
        "Rs 149",
        "Class 9",
        listOf("French Revolution", "Physical Features of India", "People as Resource", "Democratic Rights", "Poverty as a Challenge"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.Public,
        Color(0xFF8D6E63)
    ),
    NewCourseData(
        "Class 10 Social Science Board Prep",
        "Board Experts",
        "Rs 249",
        "Class 10",
        listOf("Nationalism in Europe", "Resources and Development", "Money and Credit", "Political Parties", "Globalisation"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        null,
        Icons.Default.Public,
        Color(0xFF6D4C41)
    ),
    NewCourseData(
        "Class 10 English Board Prep",
        "Board Experts",
        "Rs 199",
        "Class 10",
        listOf("Reading Skills", "Writing Skills", "Grammar", "First Flight", "Footprints Without Feet"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        null,
        Icons.Default.Translate,
        Color(0xFF3949AB)
    ),
    NewCourseData(
        "Class 11 Physics Core",
        "Senior Faculty",
        "Rs 299",
        "Class 11",
        listOf("Units and Measurements", "Motion in a Straight Line", "Laws of Motion", "Work Energy Power", "Gravitation", "Thermodynamics"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        null,
        Icons.Default.Bolt,
        Color(0xFF3949AB)
    ),
    NewCourseData(
        "Class 11 Chemistry Core",
        "Senior Faculty",
        "Rs 299",
        "Class 11",
        listOf("Some Basic Concepts", "Structure of Atom", "Periodic Table", "Chemical Bonding", "Thermodynamics", "Equilibrium"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.Science,
        Color(0xFFD81B60)
    ),
    NewCourseData(
        "Class 11 Biology Core",
        "Senior Faculty",
        "Rs 299",
        "Class 11",
        listOf("The Living World", "Biological Classification", "Plant Kingdom", "Cell Structure", "Photosynthesis", "Human Physiology"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        null,
        Icons.Default.Biotech,
        Color(0xFF43A047)
    ),
    NewCourseData(
        "Class 11 Commerce Starter",
        "Commerce Faculty",
        "Rs 299",
        "Class 11",
        listOf("Book Keeping", "Journal and Ledger", "Trial Balance", "Demand", "Consumer Equilibrium", "Statistics Basics"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        null,
        Icons.Default.AccountBalance,
        Color(0xFF00897B)
    ),
    NewCourseData(
        "Class 12 Biology Board Prep",
        "IIT Faculty",
        "Rs 399",
        "Class 12",
        listOf("Reproduction", "Genetics", "Evolution", "Human Health", "Biotechnology", "Ecology"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        null,
        Icons.Default.Biotech,
        Color(0xFF43A047)
    ),
    NewCourseData(
        "Class 12 Accounts Complete Revision",
        "Commerce Faculty",
        "Rs 399",
        "Class 12",
        listOf("Partnership Accounts", "Company Accounts", "Cash Flow Statement", "Ratio Analysis", "Accounting for Not-for-Profit"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.AccountBalance,
        Color(0xFF00897B)
    ),
    NewCourseData(
        "Class 12 Economics Board Prep",
        "Commerce Faculty",
        "Rs 399",
        "Class 12",
        listOf("National Income", "Money and Banking", "Government Budget", "Balance of Payments", "Indian Economy Development"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        null,
        Icons.Default.ShowChart,
        Color(0xFF6D4C41)
    ),
    NewCourseData(
        "Class 12 Business Studies Revision",
        "Commerce Faculty",
        "Rs 349",
        "Class 12",
        listOf("Management Principles", "Business Environment", "Marketing", "Financial Management", "Consumer Protection"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        null,
        Icons.AutoMirrored.Filled.TrendingUp,
        Color(0xFF5E35B1)
    )
)


data class PlaylistItem(
    val id: String,
    val videoTitle: String,
    val youtubeUrl: String,
    val duration: String
)

data class PlaylistData(
    val id: String,
    val title: String,
    val description: String,
    val totalVideos: Int,
    val videos: List<PlaylistItem>,
    val thumbnailUrl: String = ""
)

data class NewCourseData(
    val title: String, 
    val instructor: String, 
    val price: String,
    val category: String,
    val syllabus: List<String>,
    val youtubeUrl: String? = null,
    val playlist: PlaylistData? = null,
    val courseIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val courseIconColor: Color = Color(0xFF1A237E)
)

data class LiveClassItem(
    val title: String,
    val subject: String,
    val timeLabel: String,
    val youtubeUrl: String,
    val accent: Color
)

data class StudyVideo(
    val id: String,
    val title: String,
    val subject: String,
    val youtubeUrl: String,
    val thumbnailUrl: String,
    val duration: String,
    val accent: Color
)

data class StudyNote(
    val id: String,
    val title: String,
    val subject: String,
    val pdfUrl: String,
    val size: String,
    val accent: Color
)

data class CloudUploadRequest(
    val requestId: String = "",
    val name: String = "",
    val fullPath: String = "",
    val downloadUrl: String = "",
    val folder: String = "",
    val uploaderId: String = "",
    val uploaderName: String = "",
    val uploaderEmail: String = "",
    val status: String = "pending"
)

private data class SubjectResultSummary(
    val subject: String,
    val examTitle: String,
    val scorePercent: Int,
    val correctAnswers: Int,
    val totalQuestions: Int,
    val status: String,
    val lastUpdated: String,
    val accent: Color
)

private fun uploadFileToFirebaseStorage(
    context: android.content.Context,
    storage: com.google.firebase.storage.FirebaseStorage,
    database: com.google.firebase.database.DatabaseReference,
    userId: String,
    uploaderName: String,
    uploaderEmail: String,
    folder: String,
    fileUri: Uri,
    onStatus: (String) -> Unit,
    onComplete: () -> Unit
) {
    val fileName = context.resolveDisplayName(fileUri)
    val safeName = "${System.currentTimeMillis()}_$fileName"
    val ref = storage.reference.child("users/$userId/$folder/$safeName")
    onStatus("Uploading $fileName...")
    ref.putFile(fileUri)
        .addOnSuccessListener {
            ref.downloadUrl
                .addOnSuccessListener { downloadUri ->
                    val requestId = database.push().key ?: System.currentTimeMillis().toString()
                    val request = CloudUploadRequest(
                        requestId = requestId,
                        name = fileName,
                        fullPath = ref.path,
                        downloadUrl = downloadUri.toString(),
                        folder = folder,
                        uploaderId = userId,
                        uploaderName = uploaderName,
                        uploaderEmail = uploaderEmail,
                        status = "pending"
                    )
                    database.child(requestId).setValue(request)
                        .addOnSuccessListener {
                            onStatus("$fileName uploaded successfully and sent to the admin inbox.")
                            onComplete()
                        }
                        .addOnFailureListener { error ->
                            onStatus("Upload saved but request entry failed: ${error.localizedMessage ?: "Please check database setup."}")
                        }
                }
                .addOnFailureListener { error ->
                    onStatus("File uploaded but link creation failed: ${error.localizedMessage ?: "Try again."}")
                }
        }
        .addOnFailureListener { error ->
            onStatus("Upload failed: ${error.localizedMessage ?: "Please check Firebase Storage setup."}")
        }
}

private fun loadUploadRequests(
    database: com.google.firebase.database.DatabaseReference,
    userId: String,
    isAdmin: Boolean,
    onSuccess: (List<CloudUploadRequest>, List<CloudUploadRequest>) -> Unit,
    onError: (String) -> Unit
) {
    database.get()
        .addOnSuccessListener { snapshot ->
            val allRequests = snapshot.children.mapNotNull { child ->
                child.getValue(CloudUploadRequest::class.java)?.copy(requestId = child.key ?: "")
            }
            val visibleRequests = if (isAdmin) {
                allRequests
            } else {
                allRequests.filter { it.uploaderId == userId }
            }
            val notes = visibleRequests.filter { it.folder == "notes" }
            val videos = visibleRequests.filter { it.folder == "videos" }
            onSuccess(notes, videos)
        }
        .addOnFailureListener { error ->
            onError("Unable to load upload requests: ${error.localizedMessage ?: "Database access failed."}")
        }
}

private fun deleteUploadRequest(
    storage: com.google.firebase.storage.FirebaseStorage,
    database: com.google.firebase.database.DatabaseReference,
    request: CloudUploadRequest,
    onStatus: (String) -> Unit,
    onComplete: () -> Unit
) {
    storage.reference.child(request.fullPath).delete()
        .addOnSuccessListener {
            database.child(request.requestId).removeValue()
                .addOnSuccessListener {
                    onStatus("Upload request deleted.")
                    onComplete()
                }
                .addOnFailureListener { error ->
                    onStatus("File removed but request cleanup failed: ${error.localizedMessage ?: "Try again."}")
                }
        }
        .addOnFailureListener { error ->
            onStatus("Delete failed: ${error.localizedMessage ?: "Unable to remove file."}")
        }
}

private fun configuredAdminEmails(): Set<String> =
    BuildConfig.ADMIN_EMAILS
        .split(",")
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()

private fun isConfiguredAdminEmail(email: String): Boolean {
    val normalized = email.trim().lowercase()
    return normalized in configuredAdminEmails()
}

private fun android.content.Context.resolveDisplayName(uri: Uri): String {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) {
                return cursor.getString(index)
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
}

private fun List<QuizAttemptRecord>.toSubjectResults(): List<SubjectResultSummary> =
    groupBy { it.subject }
        .mapNotNull { (subject, attempts) ->
            val latestAttempt = attempts.maxByOrNull { it.submittedAt } ?: return@mapNotNull null
            SubjectResultSummary(
                subject = subject,
                examTitle = latestAttempt.examTitle,
                scorePercent = latestAttempt.scorePercent,
                correctAnswers = latestAttempt.correctAnswers,
                totalQuestions = latestAttempt.totalQuestions,
                status = latestAttempt.status,
                lastUpdated = latestAttempt.lastUpdated,
                accent = subjectAccentColor(subject)
            )
        }
        .sortedByDescending { result ->
            firstOrNull { it.subject == result.subject }?.submittedAt ?: 0L
        }

private fun subjectAccentColor(subject: String): Color = when (subject) {
    "Maths" -> Color(0xFF2979FF)
    "Science" -> Color(0xFF00A884)
    "English" -> Color(0xFFE76F51)
    "Code" -> Color(0xFF3D7DFF)
    "AI" -> Color(0xFF6C63FF)
    "Social Science" -> Color(0xFF8E5CFF)
    else -> Color(0xFF1A237E)
}

fun studyVideoCatalog() = listOf(
    StudyVideo("vid_dbms_01", "DBMS Normalization Explained", "DBMS", "https://www.youtube.com/watch?v=GFQaEYEc8_8", "dbms_normalization_thumb", "18 min", Color(0xFF2979FF)),
    StudyVideo("vid_dbms_02", "SQL Joins Made Simple", "DBMS", "https://www.youtube.com/watch?v=9yeOJ0ZMUYw", "sql_joins_thumb", "24 min", Color(0xFF2979FF)),
    StudyVideo("vid_os_01", "Operating System Scheduling Basics", "Operating System", "https://www.youtube.com/watch?v=TPvrv6QYafI", "os_scheduling_thumb", "21 min", Color(0xFF00A884)),
    StudyVideo("vid_toc_01", "TOC DFA and NFA Concepts", "TOC", "https://www.youtube.com/watch?v=QXjU9qTsYCc", "toc_dfa_thumb", "17 min", Color(0xFF8E5CFF)),
    StudyVideo("vid_cn_01", "OSI Model in Computer Networks", "Computer Networks", "https://www.youtube.com/watch?v=vv4y_uOneC0", "osi_model_thumb", "19 min", Color(0xFFE76F51)),
    StudyVideo("vid_ds_01", "Stack and Queue in Data Structures", "Data Structures", "https://www.youtube.com/watch?v=wjI1WNcIntg", "stack_queue_thumb", "26 min", Color(0xFF3D7DFF)),
    StudyVideo("vid_java_01", "Java OOP Concepts for Beginners", "Java", "https://www.youtube.com/watch?v=UmnCZ7-9yDY", "java_oop_thumb", "23 min", Color(0xFFFF8A65)),
    StudyVideo("vid_python_01", "Python Functions and Modules", "Python", "https://www.youtube.com/watch?v=CqvZ3vGoGs0", "python_modules_thumb", "20 min", Color(0xFFFFB300))
)

fun studyNoteCatalog() = listOf(
    StudyNote("note_dbms_01", "DBMS Unit 1 Summary", "DBMS", "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf", "1.8 MB", Color(0xFF2979FF)),
    StudyNote("note_dbms_02", "SQL Query Practice Sheet", "DBMS", "https://www.africau.edu/images/default/sample.pdf", "1.2 MB", Color(0xFF2979FF)),
    StudyNote("note_os_01", "Operating System Process Notes", "Operating System", "https://www.clickdimensions.com/links/TestPDFfile.pdf", "2.1 MB", Color(0xFF00A884)),
    StudyNote("note_toc_01", "TOC Automata Quick Revision", "TOC", "https://www.orimi.com/pdf-test.pdf", "1.5 MB", Color(0xFF8E5CFF)),
    StudyNote("note_cn_01", "Computer Networks Layer Guide", "Computer Networks", "https://gahp.net/wp-content/uploads/2017/09/sample.pdf", "2.4 MB", Color(0xFFE76F51)),
    StudyNote("note_ds_01", "Data Structures Handwritten Notes", "Data Structures", "https://unec.edu.az/application/uploads/2014/12/pdf-sample.pdf", "2.7 MB", Color(0xFF3D7DFF)),
    StudyNote("note_java_01", "Java OOP and Exception Notes", "Java", "https://www.learningcontainer.com/wp-content/uploads/2019/09/sample-pdf-file.pdf", "1.9 MB", Color(0xFFFF8A65)),
    StudyNote("note_python_01", "Python Basics and Functions", "Python", "https://file-examples.com/storage/fe7b4def0a/sample.pdf", "1.6 MB", Color(0xFFFFB300))
)

fun getPlaylistsForCourse(courseTitle: String): PlaylistData? {
    return when(courseTitle) {
        "Advanced Android Development" -> PlaylistData(
            id = "pl_android_dev",
            title = "Android Development Playlist",
            description = "Complete Android development tutorials",
            totalVideos = 5,
            videos = listOf(
                PlaylistItem("1", "Kotlin Basics", youtubeSearchUrl("Kotlin basics Android development"), "45 min"),
                PlaylistItem("2", "Jetpack Compose Introduction", youtubeSearchUrl("Jetpack Compose introduction"), "52 min"),
                PlaylistItem("3", "MVVM Architecture", youtubeSearchUrl("MVVM architecture Android"), "38 min"),
                PlaylistItem("4", "Room Database", youtubeSearchUrl("Room database Android tutorial"), "41 min"),
                PlaylistItem("5", "Retrofit Networking", youtubeSearchUrl("Retrofit networking Android tutorial"), "35 min")
            )
        )
        "Mastering Jetpack Compose" -> PlaylistData(
            id = "pl_compose",
            title = "Jetpack Compose Playlist",
            description = "Advanced Compose tutorials",
            totalVideos = 4,
            videos = listOf(
                PlaylistItem("1", "Compose Basics", youtubeSearchUrl("Jetpack Compose basics"), "40 min"),
                PlaylistItem("2", "State Management", youtubeSearchUrl("Jetpack Compose state management"), "50 min"),
                PlaylistItem("3", "Animations", youtubeSearchUrl("Jetpack Compose animations"), "45 min"),
                PlaylistItem("4", "Navigation", youtubeSearchUrl("Jetpack Compose navigation"), "55 min")
            )
        )
        else -> null
    }
}

fun getNewCoursesList() = baseCourses() + expandedSubjectCourses()

private fun baseCourses() = listOf(
    NewCourseData(
        "Advanced Android Development", 
        "Dr. Kevin", 
        "FREE",
        "Code",
        listOf("Introduction to Kotlin Coroutines", "Jetpack Compose Basics", "MVVM Architecture", "Room Database Integration", "Retrofit for Networking"),
        "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        getPlaylistsForCourse("Advanced Android Development"),
        Icons.Default.PhoneAndroid,
        Color(0xFF2196F3)
    ),
    NewCourseData(
        "Mastering Jetpack Compose", 
        "Sarah J.", 
        "₹599",
        "Code",
        listOf("Thinking in Compose", "Layouts & Modifiers", "State Management", "Animations in Compose", "Navigation Components"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        getPlaylistsForCourse("Mastering Jetpack Compose"),
        Icons.Default.Widgets,
        Color(0xFF9C27B0)
    ),
    NewCourseData(
        "AI & Machine Learning 2024", 
        "Prof. Mike", 
        "FREE",
        "AI",
        listOf("Linear Regression", "Neural Networks Intro", "Computer Vision Basics", "Natural Language Processing", "Building AI Models"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        getPlaylistsForCourse("AI & Machine Learning 2024"),
        Icons.Default.Psychology,
        Color(0xFF00BCD4)
    ),
    NewCourseData(
        "Graphic Design Fundamentals", 
        "Emily Rose", 
        "₹299",
        "Design",
        listOf("Color Theory", "Typography Basics", "Adobe Illustrator 101", "Logo Design Principles", "UI/UX Foundations"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        getPlaylistsForCourse("Graphic Design Fundamentals"),
        Icons.Default.Palette,
        Color(0xFFFF6F00)
    ),
    NewCourseData(
        "Digital Marketing Mastery", 
        "Alex Lee", 
        "₹399",
        "Business",
        listOf("SEO Optimization", "Social Media Marketing", "Email Campaigns", "Content Strategy", "Google Ads Guide"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        getPlaylistsForCourse("Digital Marketing Mastery"),
        Icons.AutoMirrored.Filled.TrendingUp,
        Color(0xFF4CAF50)
    ),
    NewCourseData(
        "Class 6 Foundation Pack",
        "School Faculty",
        "FREE",
        "Class 6",
        listOf("Mathematics Basics", "Science Essentials", "English Grammar", "Social Science Overview", "Daily Practice Sheets"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.School,
        Color(0xFF42A5F5)
    ),
    NewCourseData(
        "Class 7 Smart Learning",
        "School Faculty",
        "FREE",
        "Class 7",
        listOf("Integers and Fractions", "Basic Physics Concepts", "Hindi Writing", "History Chapters", "Weekly Tests"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        null,
        Icons.Default.Book,
        Color(0xFF7E57C2)
    ),
    NewCourseData(
        "Class 8 Success Batch",
        "School Faculty",
        "FREE",
        "Class 8",
        listOf("Algebra Introduction", "Force and Pressure", "Cell Structure", "Geography Maps", "Revision Assignments"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        null,
        Icons.Default.MenuBook,
        Color(0xFF26A69A)
    ),
    NewCourseData(
        "Class 9 Complete Course",
        "School Faculty",
        "₹199",
        "Class 9",
        listOf("Number Systems", "Motion", "Atoms and Molecules", "Democracy in Politics", "Sample Papers"),
        "https://www.youtube.com/watch?v=bHXmEMPPBQw",
        null,
        Icons.Default.Calculate,
        Color(0xFFFF7043)
    ),
    NewCourseData(
        "Class 10 Board Booster",
        "Expert Teachers",
        "₹299",
        "Class 10",
        listOf("Real Numbers", "Chemical Reactions", "Life Processes", "Nationalism in Europe", "Board Practice Tests"),
        "https://www.youtube.com/watch?v=1ANt4bSVRBo",
        null,
        Icons.Default.EditNote,
        Color(0xFFEF5350)
    ),
    NewCourseData(
        "Class 11 Stream Builder",
        "Senior Faculty",
        "₹349",
        "Class 11",
        listOf("Sets and Functions", "Physical World", "Cell - Structure and Function", "Statistics for Economics", "Chapter-wise Tests"),
        "https://www.youtube.com/watch?v=aircAruvnKk",
        null,
        Icons.Default.Biotech,
        Color(0xFF66BB6A)
    ),
    NewCourseData(
        "Class 12 Board Mastery",
        "Senior Faculty",
        "₹499",
        "Class 12",
        listOf("Calculus Core Topics", "Electrostatics", "Genetics and Evolution", "Business Studies Revision", "Board Exam Mock Tests"),
        "https://www.youtube.com/watch?v=YQryHvK3UNw",
        null,
        Icons.Default.Science,
        Color(0xFF5C6BC0)
    )
)
