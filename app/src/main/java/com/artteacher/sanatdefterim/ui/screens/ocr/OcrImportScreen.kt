package com.artteacher.sanatdefterim.ui.screens.ocr

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.artteacher.sanatdefterim.data.repository.StudentRepository
import com.artteacher.sanatdefterim.util.CameraHelper
import com.artteacher.sanatdefterim.util.OcrParser
import com.artteacher.sanatdefterim.util.ParsedStudent
import com.artteacher.sanatdefterim.util.PdfHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrImportScreen(
    classId: Long,
    repository: StudentRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var parsedStudents by remember { mutableStateOf<List<ParsedStudent>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    // Görsel (JPG / PNG veya Kamera Fotoğrafı) İşleme
    fun processImageUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            statusMessage = "Görsel taranıyor..."
            try {
                val image = InputImage.fromFilePath(context, uri)
                val visionText = textRecognizer.process(image).await()
                val parsed = OcrParser.parseVisionText(visionText)
                parsedStudents = parsed
                if (parsed.isEmpty()) {
                    Toast.makeText(context, "Öğrenci tablosu okunamadı. Lütfen listenin daha net bir fotoğrafını çekin veya seçin.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Görsel işlenirken hata: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                isProcessing = false
            }
        }
    }

    // PDF Belgesi İşleme (e-Okul dökümleri)
    fun processPdfUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            statusMessage = "PDF sayfaları taranıyor..."
            try {
                val bitmaps = PdfHelper.renderPdfToBitmaps(context, uri)
                if (bitmaps.isEmpty()) {
                    Toast.makeText(context, "PDF sayfaları açılamadı veya dosya boş.", Toast.LENGTH_SHORT).show()
                    isProcessing = false
                    return@launch
                }

                val allParsed = mutableListOf<ParsedStudent>()
                for ((index, bitmap) in bitmaps.withIndex()) {
                    statusMessage = "PDF Sayfa ${index + 1}/${bitmaps.size} taranıyor..."
                    val image = InputImage.fromBitmap(bitmap, 0)
                    val visionText = textRecognizer.process(image).await()
                    val parsed = OcrParser.parseVisionText(visionText)
                    allParsed.addAll(parsed)
                    bitmap.recycle()
                }

                parsedStudents = allParsed.distinctBy { 
                    if (it.studentNumber.isNotBlank()) it.studentNumber else it.fullName.lowercase() 
                }

                if (parsedStudents.isEmpty()) {
                    Toast.makeText(context, "PDF içinden öğrenci listesi ayrıştırılamadı.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "PDF işlenirken hata: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                isProcessing = false
            }
        }
    }

    // Kamera ile Liste Çekme
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            processImageUri(tempCameraUri!!)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = CameraHelper.createTempImageUri(context)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera izni verilmedi. Lütfen ayarlardan izin verin.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = CameraHelper.createTempImageUri(context)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Galeriden Görsel Seçme (JPG / PNG)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { processImageUri(it) }
    }

    // PDF Dosyası Seçme (e-Okul)
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { processPdfUri(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Listeden İçe Aktar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (parsedStudents.isNotEmpty()) {
                        val selectedCount = parsedStudents.count { it.isSelected }
                        Button(
                            onClick = {
                                scope.launch {
                                    repository.importStudentsFromOcr(classId, parsedStudents)
                                    Toast.makeText(context, "$selectedCount öğrenci sınıfa eklendi!", Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                }
                            },
                            enabled = selectedCount > 0
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kaydet ($selectedCount)")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (parsedStudents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "Sınıf Listesini Yükleyin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Kâğıt listenin fotoğrafını kamerayla çekebilir, galeriden seçebilir veya doğrudan e-Okul PDF dosyasını yükleyebilirsiniz.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(Modifier.height(24.dp))

                            if (isProcessing) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text(statusMessage, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                // 1. Kamera ile Çek Butonu
                                Button(
                                    onClick = { launchCamera() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("📷 Telefon Kamerası ile Çek")
                                }

                                Spacer(Modifier.height(10.dp))

                                // 2. Galeriden / JPG Seç Butonu
                                OutlinedButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("🖼️ Galeriden / JPG Liste Seç")
                                }

                                Spacer(Modifier.height(10.dp))

                                // 3. PDF Seç Butonu
                                OutlinedButton(
                                    onClick = { pdfPickerLauncher.launch("application/pdf") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("📄 PDF Liste Seç (e-Okul)")
                                }
                            }
                        }
                    }
                }
            } else {
                // Taranan Öğrenci Listesi & Seçim
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allSelected = parsedStudents.all { it.isSelected }
                    TextButton(
                        onClick = {
                            parsedStudents = parsedStudents.map { it.copy(isSelected = !allSelected) }
                        }
                    ) {
                        Icon(
                            if (allSelected) Icons.Default.Clear else Icons.Default.SelectAll,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (allSelected) "Seçimi Kaldır" else "Tümünü Seç")
                    }

                    Text(
                        "${parsedStudents.count { it.isSelected }} / ${parsedStudents.size} Seçili",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedButton(
                        onClick = { parsedStudents = emptyList() }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yeniden Tara")
                    }
                }

                Text(
                    "Sadece kendi öğrencilerinizi işaretleyin; gerekirse isim ve numaraları düzenleyin:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(parsedStudents) { index, student ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (student.isSelected)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else
                                    MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = student.isSelected,
                                    onCheckedChange = { checked ->
                                        parsedStudents = parsedStudents.toMutableList().also { list ->
                                            list[index] = student.copy(isSelected = checked)
                                        }
                                    }
                                )

                                OutlinedTextField(
                                    value = student.studentNumber,
                                    onValueChange = { newNo ->
                                        parsedStudents = parsedStudents.toMutableList().also { list ->
                                            list[index] = student.copy(studentNumber = newNo)
                                        }
                                    },
                                    label = { Text("No", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.width(80.dp),
                                    singleLine = true
                                )

                                Spacer(Modifier.width(8.dp))

                                OutlinedTextField(
                                    value = student.fullName,
                                    onValueChange = { newName ->
                                        parsedStudents = parsedStudents.toMutableList().also { list ->
                                            list[index] = student.copy(fullName = newName)
                                        }
                                    },
                                    label = { Text("Ad Soyad", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )

                                IconButton(
                                    onClick = {
                                        parsedStudents = parsedStudents.toMutableList().also { list ->
                                            list.removeAt(index)
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Sil",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    item {
                        TextButton(
                            onClick = {
                                parsedStudents = parsedStudents + ParsedStudent(studentNumber = "", fullName = "Yeni Öğrenci")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Elle Ekstra Öğrenci Ekle")
                        }
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
