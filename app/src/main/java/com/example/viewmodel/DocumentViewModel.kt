package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.AppDatabase
import com.example.data.ScannedDocument
import com.example.data.ScannedDocumentDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

private const val TAG = "DocumentViewModel"

sealed interface ProcessingStatus {
    object Idle : ProcessingStatus
    object Loading : ProcessingStatus
    data class Success(val markdown: String) : ProcessingStatus
    data class Error(val message: String) : ProcessingStatus
}

class DocumentViewModel(private val dao: ScannedDocumentDao) : ViewModel() {

    // Document History flow from Room
    val documents: StateFlow<List<ScannedDocument>> = dao.getAllDocuments()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current operating states
    private val _selectedUri = MutableStateFlow<Uri?>(null)
    val selectedUri: StateFlow<Uri?> = _selectedUri.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _processingStatus = MutableStateFlow<ProcessingStatus>(ProcessingStatus.Idle)
    val processingStatus: StateFlow<ProcessingStatus> = _processingStatus.asStateFlow()

    // Template option
    private val _selectedTemplate = MutableStateFlow("Standard OCR Layout")
    val selectedTemplate: StateFlow<String> = _selectedTemplate.asStateFlow()

    // Editor / View State
    private val _currentEditingDoc = MutableStateFlow<ScannedDocument?>(null)
    val currentEditingDoc: StateFlow<ScannedDocument?> = _currentEditingDoc.asStateFlow()

    // Temporary Camera URI holder
    private var tempCameraUri: Uri? = null

    fun setTemplate(template: String) {
        _selectedTemplate.value = template
    }

    /**
     * Create a secure cache file to write incoming high-res photos
     */
    fun createTempImageFile(context: Context): Uri? {
        return try {
            val cacheDir = context.cacheDir
            val tempFile = File.createTempFile("scribe_scan_", ".jpg", cacheDir)
            val providerAuthority = "${context.packageName}.provider"
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                providerAuthority,
                tempFile
            )
            tempCameraUri = uri
            uri
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create temp camera file", e)
            null
        }
    }

    /**
     * Set selected URI from Gallery
     */
    fun selectImageUri(context: Context, uri: Uri) {
        _selectedUri.value = uri
        _currentEditingDoc.value = null // Switch focus from viewing past doc to editing new
        _processingStatus.value = ProcessingStatus.Idle
        loadBitmap(context, uri)
    }

    /**
     * Set photo URI from Camera
     */
    fun selectCameraPhoto(context: Context) {
        val uri = tempCameraUri ?: return
        _selectedUri.value = uri
        _currentEditingDoc.value = null
        _processingStatus.value = ProcessingStatus.Idle
        loadBitmap(context, uri)
    }

    private fun loadBitmap(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                _capturedBitmap.value = null
                val bitmap = decodeSampledBitmapFromUri(context, uri, 1200, 1200)
                _capturedBitmap.value = bitmap
            } catch (e: Exception) {
                Log.e(TAG, "Unabler to decode Uri to Bitmap", e)
                _processingStatus.value = ProcessingStatus.Error("Failed to decode image: ${e.message}")
            }
        }
    }

    /**
     * Starts the AI Processing & Structure generation
     */
    fun processImageWithGemini(context: Context) {
        val bitmap = _capturedBitmap.value ?: return
        val template = _selectedTemplate.value
        
        _processingStatus.value = ProcessingStatus.Loading

        viewModelScope.launch {
            val result = GeminiClient.transcribeAndStructure(bitmap, template)
            result.onSuccess { markdownText ->
                _processingStatus.value = ProcessingStatus.Success(markdownText)
                
                // Automatically save scanned doc in local Room DB history
                saveNewDocumentInHistory(context, markdownText)
            }
            result.onFailure { exception ->
                _processingStatus.value = ProcessingStatus.Error(exception.message ?: "Unknown scanning error.")
            }
        }
    }

    private fun saveNewDocumentInHistory(context: Context, markdownText: String) {
        viewModelScope.launch {
            try {
                // Determine a nice default title
                val lines = markdownText.split("\n")
                var title = lines.firstOrNull { it.trim().startsWith("# ") }?.substring(2)?.trim()
                if (title.isNullOrBlank()) {
                    title = "Scanned Note - " + java.text.SimpleDateFormat(
                        "yyyy-MMM-dd HH:mm",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date())
                }

                // Copy original image file to internal storage for local persistent access
                val internalImgPath = saveUriToInternalStorage(context, _selectedUri.value)

                val document = ScannedDocument(
                    title = title,
                    originalImagePath = internalImgPath,
                    rawText = markdownText.replace("#", "").replace("**", ""), // simplified raw text
                    formattedMarkdown = markdownText,
                    templateType = _selectedTemplate.value
                )

                val savedId = dao.insertDocument(document)
                // Focus newly saved document
                _currentEditingDoc.value = document.copy(id = savedId.toInt())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save scanned document in database", e)
            }
        }
    }

    /**
     * Set active editing focused document
     */
    fun setEditingDocument(doc: ScannedDocument?) {
        _currentEditingDoc.value = doc
        _processingStatus.value = ProcessingStatus.Idle
        _selectedUri.value = doc?.originalImagePath?.let { Uri.parse(it) }
        _capturedBitmap.value = null
    }

    /**
     * Save/Update modified markdown text in Editor
     */
    fun updateDocumentContent(updatedMarkdown: String) {
        val current = _currentEditingDoc.value ?: return
        viewModelScope.launch {
            // Re-derive title if header changed
            val lines = updatedMarkdown.split("\n")
            var newTitle = lines.firstOrNull { it.trim().startsWith("# ") }?.substring(2)?.trim() ?: current.title
            if (newTitle.isBlank()) {
                newTitle = current.title
            }

            val updatedObj = current.copy(
                title = newTitle,
                formattedMarkdown = updatedMarkdown,
                rawText = updatedMarkdown.replace("#", "").replace("**", "")
            )
            dao.updateDocument(updatedObj)
            _currentEditingDoc.value = updatedObj
        }
    }

    /**
     * Delete document
     */
    fun deleteDocument(doc: ScannedDocument) {
        viewModelScope.launch {
            dao.deleteDocument(doc)
            if (_currentEditingDoc.value?.id == doc.id) {
                _currentEditingDoc.value = null
                _selectedUri.value = null
                _capturedBitmap.value = null
            }
        }
    }

    fun clearActiveScan() {
        _selectedUri.value = null
        _capturedBitmap.value = null
        _processingStatus.value = ProcessingStatus.Idle
        _currentEditingDoc.value = null
    }

    /**
     * Copy user selected input stream to local private storage
     */
    private fun saveUriToInternalStorage(context: Context, uri: Uri?): String? {
        if (uri == null) return null
        return try {
            val fileName = "scan_img_${System.currentTimeMillis()}.jpg"
            val fileObj = File(context.filesDir, fileName)
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val outputStream = FileOutputStream(fileObj)
            
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            
            // Return Uri representing internal file
            Uri.fromFile(fileObj).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save image locally", e)
            null
        }
    }

    /**
     * Efficiently decode high-res camera bitmap to avoid OutOfMemory errors
     */
    private fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false

            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding bitmap", e)
            null
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}

class DocumentViewModelFactory(private val dao: ScannedDocumentDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DocumentViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DocumentViewModel(dao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
