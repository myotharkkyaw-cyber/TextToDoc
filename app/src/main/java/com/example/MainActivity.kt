package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppDatabase
import com.example.data.ScannedDocument
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DocumentExporter
import com.example.viewmodel.DocumentViewModel
import com.example.viewmodel.DocumentViewModelFactory
import com.example.viewmodel.ProcessingStatus

class MainActivity : ComponentActivity() {
    private val viewModel: DocumentViewModel by viewModels {
        val db = AppDatabase.getDatabase(applicationContext)
        DocumentViewModelFactory(db.scannedDocumentDao())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen(viewModel)
            }
        }
    }
}

enum class NavigationTab {
    SCANNER, HISTORY, EDITOR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: DocumentViewModel) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(NavigationTab.SCANNER) }
    
    val selectedDoc by viewModel.currentEditingDoc.collectAsState()
    val isProcessing by viewModel.processingStatus.collectAsState()

    // Redirect screen focus based on data triggers
    if (selectedDoc != null && activeTab == NavigationTab.SCANNER && isProcessing is ProcessingStatus.Success) {
        activeTab = NavigationTab.EDITOR
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (activeTab != NavigationTab.EDITOR) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .background(Color(0xFFFDFBFF))
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF3F51B5))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Scribe AI",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1B1F)
                            )
                            Text(
                                text = "Powered by Gemini AI",
                                fontSize = 10.sp,
                                color = Color(0xFF5C6BC0),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    IconButton(
                        onClick = { /* Account Profile details / visual */ },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile",
                            tint = Color(0xFF757575),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFFF3F3F9),
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.systemBars
            ) {
                NavigationBarItem(
                    selected = activeTab == NavigationTab.SCANNER,
                    onClick = { activeTab = NavigationTab.SCANNER },
                    icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Home") },
                    label = { Text("Home", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF3F51B5),
                        selectedTextColor = Color(0xFF3F51B5),
                        indicatorColor = Color(0xFFE8EAF6),
                        unselectedIconColor = Color(0xFF757575),
                        unselectedTextColor = Color(0xFF757575)
                    ),
                    modifier = Modifier.testTag("scanner_tab_item")
                )
                
                NavigationBarItem(
                    selected = activeTab == NavigationTab.HISTORY,
                    onClick = { activeTab = NavigationTab.HISTORY },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Files") },
                    label = { Text("Files", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF3F51B5),
                        selectedTextColor = Color(0xFF3F51B5),
                        indicatorColor = Color(0xFFE8EAF6),
                        unselectedIconColor = Color(0xFF757575),
                        unselectedTextColor = Color(0xFF757575)
                    ),
                    modifier = Modifier.testTag("history_tab_item")
                )

                NavigationBarItem(
                    selected = activeTab == NavigationTab.EDITOR,
                    onClick = { activeTab = NavigationTab.EDITOR },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Editor") },
                    label = { Text("Editor", fontWeight = FontWeight.SemiBold) },
                    enabled = selectedDoc != null,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF3F51B5),
                        selectedTextColor = Color(0xFF3F51B5),
                        indicatorColor = Color(0xFFE8EAF6),
                        unselectedIconColor = Color(0xFF757575),
                        unselectedTextColor = Color(0xFF757575),
                        disabledIconColor = Color(0xFFBDBDBD),
                        disabledTextColor = Color(0xFFBDBDBD)
                    ),
                    modifier = Modifier.testTag("editor_tab_item")
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = Color(0xFFFDFBFF)
        ) {
            when (activeTab) {
                NavigationTab.SCANNER -> ScannerTab(viewModel, onNavigateToEditor = { activeTab = NavigationTab.EDITOR })
                NavigationTab.HISTORY -> HistoryTab(viewModel, onSelectDoc = { activeTab = NavigationTab.EDITOR })
                NavigationTab.EDITOR -> EditorTab(viewModel)
            }
        }
    }
}

@Composable
fun ScannerTab(viewModel: DocumentViewModel, onNavigateToEditor: () -> Unit) {
    val context = LocalContext.current
    val capturedBitmap by viewModel.capturedBitmap.collectAsState()
    val selectedUri by viewModel.selectedUri.collectAsState()
    val processingStatus by viewModel.processingStatus.collectAsState()
    val selectedTemplate by viewModel.selectedTemplate.collectAsState()

    // Setup launchers for camera/gallery capture
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.selectImageUri(context, uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            viewModel.selectCameraPhoto(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (capturedBitmap == null && selectedUri == null) {
            // Elegant modern Indigo Hero Banner (matches the template mock completely)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEEF0FA)),
                border = BorderStroke(1.dp, Color(0xFFDCDFEF)),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Badge
                    Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFD1C4E9), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "POWERED BY GEMINI",
                            color = Color(0xFF3F51B5),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Digitize your notes instantly",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1B2F),
                        lineHeight = 28.sp
                    )
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Text(
                        text = "Convert messy handwriting to structured PDF, Docx, or TXT using advanced AI vision.",
                        fontSize = 13.sp,
                        color = Color(0xFF4C4D61),
                        lineHeight = 18.sp
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Scan Now Action Button
                        Button(
                            onClick = {
                                val uri = viewModel.createTempImageFile(context)
                                if (uri != null) {
                                    cameraLauncher.launch(uri)
                                } else {
                                    Toast.makeText(context, "Could not open camera helper", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3F51B5)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("camera_option_card")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Camera",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Scan Now",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }

                        // Upload Action Button
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF3F51B5)),
                            border = BorderStroke(1.dp, Color(0xFFC5CAE9)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("gallery_option_card")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Upload File",
                                tint = Color(0xFF3F51B5),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Upload",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF3F51B5),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        } else {
            // Selected image preview Frame
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Document Selected",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF5C6BC0),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F5F3))
                    ) {
                        if (capturedBitmap != null) {
                            Image(
                                bitmap = capturedBitmap!!.asImageBitmap(),
                                contentDescription = "Scan Preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            AsyncImage(
                                model = selectedUri,
                                contentDescription = "Scan Preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        
                        // Clear selected button
                        IconButton(
                            onClick = { viewModel.clearActiveScan() },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Selection",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Step 2 Title
        Text(
            text = "CHOOSE STRUCTURING TEMPLATE",
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color(0xFF757575),
            letterSpacing = 1.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        val templates = listOf(
            Triple("Standard OCR Text", "Clean formatted transcription & sections", Icons.Default.Article),
            Triple("Meeting Minutes Layout", "Formats dates, attendees, and checklist actions", Icons.Default.EventNote),
            Triple("Formal Document Setup", "Prepares business headers, letters, and signature footers", Icons.Default.Book),
            Triple("Study Notes Summary", "Generates summarized terms, summaries, and key points", Icons.Default.MenuBook),
            Triple("Receipt & Form Invoicing", "Tabulates pricing lists, line totals, and records", Icons.Default.Receipt)
        )

        templates.forEach { (name, desc, icon) ->
            val isSelected = selectedTemplate == name
            val cardBg = if (isSelected) Color(0xFFF2F3FC) else Color.White
            val borderStroke = if (isSelected) BorderStroke(1.5.dp, Color(0xFF3F51B5)) else BorderStroke(1.dp, Color(0xFFE4E6ED))
            val titleColor = if (isSelected) Color(0xFF3F51B5) else Color(0xFF1C1B1F)

            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { viewModel.setTemplate(name) },
                border = borderStroke,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0xFFE8EAF6) else Color(0xFFF3F3F9))
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) Color(0xFF3F51B5) else Color(0xFF90A4AE),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            fontSize = 14.sp
                        )
                        Text(
                            text = desc,
                            fontSize = 11.sp,
                            color = Color(0xFF6F6F7F)
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.TaskAlt,
                            contentDescription = "Active",
                            tint = Color(0xFF3F51B5),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Actions & Processing Indicator
        when (processingStatus) {
            is ProcessingStatus.Idle -> {
                Button(
                    onClick = { viewModel.processImageWithGemini(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_button"),
                    enabled = (capturedBitmap != null || selectedUri != null),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3F51B5),
                        disabledContainerColor = Color(0xFFE4E4E9)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PostAdd,
                        contentDescription = null,
                        tint = if (capturedBitmap != null || selectedUri != null) Color.White else Color(0xFF90A4AE),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Transcribe & Format with Gemini",
                        fontWeight = FontWeight.Bold,
                        color = if (capturedBitmap != null || selectedUri != null) Color.White else Color(0xFF90A4AE)
                    )
                }
            }
            is ProcessingStatus.Loading -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Gemini is transcribing & structuring your handwritten file...",
                        color = Color(0xFF3F51B5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFF3F51B5),
                        trackColor = Color(0xFFE8EAF6)
                    )
                }
            }
            is ProcessingStatus.Success -> {
                Button(
                    onClick = { onNavigateToEditor() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.TaskAlt, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Conversion Success! Open Editor",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            is ProcessingStatus.Error -> {
                val errorMsg = (processingStatus as ProcessingStatus.Error).message
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFDE8E8))
                        .border(1.dp, Color(0xFFF8B4B4), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Error Conversion:\n$errorMsg",
                        color = Color(0xFFC81E1E),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.processImageWithGemini(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Retry scanning document", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun HistoryTab(viewModel: DocumentViewModel, onSelectDoc: () -> Unit) {
    val documentsState by viewModel.documents.collectAsState()
    var searchKeyword by remember { mutableStateOf("") }

    val filteredDocs = documentsState.filter {
        it.title.contains(searchKeyword, ignoreCase = true) ||
        it.rawText.contains(searchKeyword, ignoreCase = true) ||
        it.templateType.contains(searchKeyword, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Tab Header
        Text(
            text = "Scanned Archives",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1C1B1F)
        )
        Text(
            text = "Access and export your previously processed files",
            fontSize = 12.sp,
            color = Color(0xFF5A5F7A)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar with nice clean white background
        OutlinedTextField(
            value = searchKeyword,
            onValueChange = { searchKeyword = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("document_search_input"),
            placeholder = { Text("Search document history...", color = Color(0xFF757575)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF757575)) },
            trailingIcon = if (searchKeyword.isNotEmpty()) {
                {
                    IconButton(onClick = { searchKeyword = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = Color(0xFF757575))
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF3F51B5),
                unfocusedBorderColor = Color(0xFFDCDFEF),
                focusedTextColor = Color(0xFF1C1B1F),
                unfocusedTextColor = Color(0xFF1C1B1F)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredDocs.isEmpty()) {
            // Creative empty state inside card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(30.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFEEF0FA))
                            .padding(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Empty",
                            tint = Color(0xFF3F51B5),
                            modifier = Modifier.size(52.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (searchKeyword.isEmpty()) "No Archives Found" else "No matching files",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1C1B1F),
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (searchKeyword.isEmpty()) {
                            "You haven't scanned any handwritten documents yet. Head over to 'Home' to transcribe your first image."
                        } else {
                            "Try searching with a different keyword or check the spelling."
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF5A5F7A),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredDocs, key = { it.id }) { doc ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setEditingDocument(doc)
                                onSelectDoc()
                            },
                        border = BorderStroke(1.dp, Color(0xFFE4E6ED))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Icon Box depending on Template style
                                val (containerBg, iconColor, icon) = when (doc.templateType) {
                                    "Meeting Minutes Layout" -> Triple(Color(0xFFE8F0FE), Color(0xFF1967D2), Icons.Default.EventNote)
                                    "Study Notes Summary" -> Triple(Color(0xFFF3E5F5), Color(0xFF8E24AA), Icons.Default.MenuBook)
                                    "Receipt & Form Invoicing" -> Triple(Color(0xFFE2F3EB), Color(0xFF137333), Icons.Default.Receipt)
                                    else -> Triple(Color(0xFFFFF3E0), Color(0xFFE65100), Icons.Default.Description)
                                }

                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(containerBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = iconColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        // Title Heading
                                        Text(
                                            text = doc.title,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1C1B1F),
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        // Meta Info Row
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFFF1F3F4))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = doc.templateType,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFF5F6368),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            // Simple Timestamp
                                            val dateString = java.text.SimpleDateFormat(
                                                "MMM dd, yyyy",
                                                java.util.Locale.getDefault()
                                            ).format(java.util.Date(doc.createdAt))
                                            Text(
                                                text = dateString,
                                                fontSize = 11.sp,
                                                color = Color(0xFF757575)
                                            )
                                        }
                                    }
                                }
                                
                                // Direct Delete Action with 48dp target standard touch padding
                                IconButton(
                                    onClick = { viewModel.deleteDocument(doc) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete entry",
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Text snippet preview
                            Text(
                                text = doc.rawText.trim(),
                                fontSize = 12.sp,
                                color = Color(0xFF5A5F7A),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorTab(viewModel: DocumentViewModel) {
    val context = LocalContext.current
    val currentDoc by viewModel.currentEditingDoc.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    if (currentDoc == null) {
        // Redundant check, fallback error graphic representation
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Please select or scan a document first.", color = Color.Gray)
        }
        return
    }

    var editedMarkdown by remember(currentDoc?.id) { mutableStateOf(currentDoc?.formattedMarkdown ?: "") }
    var isImageCollapsibleExpanded by remember { mutableStateOf(false) }

    // Launcher for exporting as PDF file
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    DocumentExporter.exportToPdf(currentDoc!!.title, editedMarkdown, os)
                }
                Toast.makeText(context, "Successfully exported PDF!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to write PDF: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Launcher for exporting as Word File
    val createWordLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/msword")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    DocumentExporter.exportToWordDoc(currentDoc!!.title, editedMarkdown, os)
                }
                Toast.makeText(context, "Successfully exported Word Document!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to write Word Document: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Editor Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Document Editor",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1B1F)
                )
                Text(
                    text = currentDoc!!.title,
                    fontSize = 12.sp,
                    color = Color(0xFF3F51B5),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Collapse/expand source image helper trigger
            if (currentDoc!!.originalImagePath != null) {
                IconButton(
                    onClick = { isImageCollapsibleExpanded = !isImageCollapsibleExpanded },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEEF0FA))
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isImageCollapsibleExpanded) Icons.Default.Close else Icons.Default.Image,
                        contentDescription = "Original Scanned Image preview",
                        tint = Color(0xFF3F51B5),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Collapsible Source Image Graphic preview drawer
        AnimatedVisibility(
            visible = isImageCollapsibleExpanded && currentDoc!!.originalImagePath != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(bottom = 12.dp),
                border = BorderStroke(1.dp, Color(0xFFE4E6ED)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = Uri.parse(currentDoc!!.originalImagePath!!),
                        contentDescription = "Original Scanned View",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(topEnd = 8.dp))
                            .padding(6.dp)
                    ) {
                        Text("Original Source View", fontSize = 10.sp, color = Color.White)
                    }
                }
            }
        }

        // Action controls toolbar: Word format extensions, copying, deleting
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header button
            OutlinedButton(
                onClick = { editedMarkdown += "\n## " },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF3F51B5)),
                border = BorderStroke(1.dp, Color(0xFFC5CAE9)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.FormatBold, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Header", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            // Bullet list button
            OutlinedButton(
                onClick = { editedMarkdown += "\n* " },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF3F51B5)),
                border = BorderStroke(1.dp, Color(0xFFC5CAE9)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Bullet", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            // Direct Copy plain text
            OutlinedButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(editedMarkdown))
                    Toast.makeText(context, "Copied document structure to clipboard!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF3F51B5)),
                border = BorderStroke(1.dp, Color(0xFFC5CAE9)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Large robust editor body
        OutlinedTextField(
            value = editedMarkdown,
            onValueChange = {
                editedMarkdown = it
                viewModel.updateDocumentContent(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("markdown_editor_field"),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF1C1B1F),
                lineHeight = 18.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = Color(0xFF1C1B1F),
                unfocusedTextColor = Color(0xFF1C1B1F),
                focusedBorderColor = Color(0xFF3F51B5),
                unfocusedBorderColor = Color(0xFFDCDFEF)
            ),
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Structure your text document...", color = Color.Gray) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Professional Exporter Action Layout (PDF or Word DOCX/doc)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // EXPORT AS PDF
            Button(
                onClick = {
                    val sanitizedTitle = currentDoc!!.title.replace("[^a-zA-Z0-9]".toRegex(), "_")
                    createPdfLauncher.launch("${sanitizedTitle}.pdf")
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("export_pdf_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export PDF", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }

            // EXPORT AS WORD DOCUMENT (.doc)
            Button(
                onClick = {
                    val sanitizedTitle = currentDoc!!.title.replace("[^a-zA-Z0-9]".toRegex(), "_")
                    createWordLauncher.launch("${sanitizedTitle}.doc")
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("export_word_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export Word", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }

            // Direct Native Sharing icon
            IconButton(
                onClick = {
                    try {
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, currentDoc!!.title)
                            putExtra(android.content.Intent.EXTRA_TEXT, editedMarkdown)
                        }
                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Document Structure"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Unable to share: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF303F9F))
                    .size(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share Document Text",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
