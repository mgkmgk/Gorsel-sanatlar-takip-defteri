package com.artteacher.sanatdefterim.ui.screens.student

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.artteacher.sanatdefterim.data.local.entity.ArtworkEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentNoteEntity
import com.artteacher.sanatdefterim.data.repository.StudentRepository
import com.artteacher.sanatdefterim.util.CameraHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: Long,
    repository: StudentRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val student by repository.getStudentById(studentId).collectAsState(initial = null)
    val artworks by repository.getArtworksByStudent(studentId).collectAsState(initial = emptyList())
    val notes by repository.getNotesByStudent(studentId).collectAsState(initial = emptyList())

    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabTitles = listOf("Çalışmalar (${artworks.size})", "Notlar (${notes.size})")

    var showAddArtworkDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showEditStudentDialog by remember { mutableStateOf(false) }
    var selectedArtworkToEdit by remember { mutableStateOf<ArtworkEntity?>(null) }
    var selectedNoteToEdit by remember { mutableStateOf<StudentNoteEntity?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Profil Fotoğrafı (Vesikalık) Kamera Launcher
    val takeAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null && student != null) {
            scope.launch {
                val ok = repository.updateStudentAvatar(student!!, tempCameraUri!!)
                if (ok) Toast.makeText(context, "Vesikalık fotoğraf güncellendi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Profil Kamera İzni İsteği
    val avatarCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = CameraHelper.createTempImageUri(context)
            tempCameraUri = uri
            takeAvatarLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Kamera izni verilmedi. Lütfen izin verin veya galeriden seçin.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchAvatarCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = CameraHelper.createTempImageUri(context)
            tempCameraUri = uri
            takeAvatarLauncher.launch(uri)
        } else {
            avatarCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Profil Fotoğrafı (Vesikalık) Galeri Launcher
    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            if (student != null) {
                scope.launch {
                    val ok = repository.updateStudentAvatar(student!!, it)
                    if (ok) Toast.makeText(context, "Vesikalık fotoğraf güncellendi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(student?.fullName ?: "Öğrenci Detayı", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditStudentDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Bilgileri Düzenle")
                    }
                    IconButton(onClick = { showDeleteConfirmDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Öğrenciyi Sil", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTabIndex == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddArtworkDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Çalışma Ekle") }
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showAddNoteDialog = true },
                    icon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                    text = { Text("Not Ekle") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Profil Üst Bilgisi Kartı
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Vesikalık Fotoğraf Alanı
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { showAvatarOptionsDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (student?.avatarUri != null && File(student!!.avatarUri!!).exists()) {
                            AsyncImage(
                                model = File(student!!.avatarUri!!),
                                contentDescription = "Vesikalık",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            val initials = student?.fullName?.split(" ")
                                ?.filter { it.isNotBlank() }
                                ?.take(2)
                                ?.mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                ?.joinToString("") ?: "Ö"
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    Column {
                        Text(
                            text = student?.fullName ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (!student?.studentNumber.isNullOrBlank()) "Okul No: ${student?.studentNumber}" else "Numarasız",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Vesikalık fotoğraf eklemek için dokunun (İsteğe bağlı)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sekmeler
            TabRow(selectedTabIndex = selectedTabIndex) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }

            // Sekme İçerikleri
            if (selectedTabIndex == 0) {
                // Çalışmalar Portfolyosu
                if (artworks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Henüz bir resim veya çalışma kaydı eklenmedi.\n'Çalışma Ekle' butonuna basarak fotoğraflı veya fotoğrafsız kayıt oluşturabilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(artworks) { artwork ->
                            ArtworkCard(
                                artwork = artwork,
                                onClick = { selectedArtworkToEdit = artwork },
                                onDelete = {
                                    scope.launch {
                                        repository.deleteArtwork(artwork)
                                        Toast.makeText(context, "Çalışma silindi", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                // Öğretmen Gözlem Notları
                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Bu öğrenci için henüz not girilmedi.\n(Örn: 'Derse katılımı harika', 'Malzemesini unuttu', 'Veliyle görüşüldü')",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(notes) { note ->
                            NoteCard(
                                note = note,
                                onClick = { selectedNoteToEdit = note },
                                onDelete = {
                                    scope.launch {
                                        repository.deleteNote(note)
                                        Toast.makeText(context, "Not silindi", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Vesikalık Seçenekleri Diyaloğu
    if (showAvatarOptionsDialog) {
        Dialog(onDismissRequest = { showAvatarOptionsDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Öğrenci Vesikalık Fotoğrafı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Vesikalık fotoğraf ekleme zorunlu değildir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            showAvatarOptionsDialog = false
                            launchAvatarCamera()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("📷 Kamerayla Çek")
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            showAvatarOptionsDialog = false
                            pickAvatarLauncher.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("🖼️ Galeriden Seç")
                    }

                    if (student?.avatarUri != null) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                showAvatarOptionsDialog = false
                                student?.let {
                                    scope.launch {
                                        repository.removeStudentAvatar(it)
                                        Toast.makeText(context, "Fotoğraf kaldırıldı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Fotoğrafı Kaldır")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showAvatarOptionsDialog = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Kapat")
                    }
                }
            }
        }
    }

    // Öğrenci Bilgilerini Düzenleme Diyaloğu
    if (showEditStudentDialog && student != null) {
        var editNo by remember(student) { mutableStateOf(student!!.studentNumber) }
        var editName by remember(student) { mutableStateOf(student!!.fullName) }

        Dialog(onDismissRequest = { showEditStudentDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Öğrenci Bilgilerini Düzenle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = editNo,
                        onValueChange = { editNo = it },
                        label = { Text("Okul Numarası") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Adı Soyadı") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showEditStudentDialog = false }) { Text("İptal") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editName.isNotBlank()) {
                                    scope.launch {
                                        repository.updateStudentInfo(student!!, editNo, editName)
                                        Toast.makeText(context, "Öğrenci bilgileri güncellendi", Toast.LENGTH_SHORT).show()
                                        showEditStudentDialog = false
                                    }
                                }
                            }
                        ) {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }
    }

    // Öğrenciyi Silme Onay Diyaloğu
    if (showDeleteConfirmDialog && student != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Öğrenciyi Sil") },
            text = { Text("${student!!.fullName} adlı öğrenciyi silmek istediğinize emin misiniz? (Öğrenciye ait tüm çalışmalar ve notlar kalıcı olarak silinecektir).") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteStudent(student!!)
                            Toast.makeText(context, "${student!!.fullName} silindi", Toast.LENGTH_SHORT).show()
                            showDeleteConfirmDialog = false
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Vazgeç") }
            }
        )
    }

    // Çalışmaya Dokunulduğunda Açılan: Düzenleme ve Değişiklik Diyaloğu
    if (selectedArtworkToEdit != null) {
        EditArtworkDialog(
            artwork = selectedArtworkToEdit!!,
            repository = repository,
            onDismiss = { selectedArtworkToEdit = null }
        )
    }

    // Nota Dokunulduğunda Açılan: Not Düzenleme ve Değişiklik Diyaloğu
    if (selectedNoteToEdit != null) {
        EditNoteDialog(
            note = selectedNoteToEdit!!,
            repository = repository,
            onDismiss = { selectedNoteToEdit = null }
        )
    }

    // Yeni Çalışma Ekleme Diyaloğu
    if (showAddArtworkDialog) {
        AddArtworkDialog(
            studentId = studentId,
            repository = repository,
            onDismiss = { showAddArtworkDialog = false }
        )
    }

    // Not Ekleme Diyaloğu
    if (showAddNoteDialog) {
        AddNoteDialog(
            studentId = studentId,
            repository = repository,
            onDismiss = { showAddNoteDialog = false }
        )
    }
}

@Composable
fun ArtworkCard(
    artwork: ArtworkEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            if (artwork.imagePath != null && File(artwork.imagePath).exists()) {
                AsyncImage(
                    model = File(artwork.imagePath),
                    contentDescription = artwork.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            artwork.techniqueTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = artwork.title.ifBlank { "Çalışma" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "${artwork.techniqueTag} • Dokunun: Düzenle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = formatDate(artwork.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun NoteCard(
    note: StudentNoteEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SuggestionChip(
                        onClick = onClick,
                        label = { Text(note.tag, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(28.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatDate(note.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(text = note.noteText, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Düzenlemek için dokunun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            IconButton(onClick = onClick) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Düzenle",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Mevcut bir nota tıklandığında açılan Not Düzenleme ve Değişiklik Diyaloğu
 */
@Composable
fun EditNoteDialog(
    note: StudentNoteEntity,
    repository: StudentRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var noteText by remember(note) { mutableStateOf(note.noteText) }
    var selectedTag by remember(note) { mutableStateOf(note.tag) }
    var isSaving by remember { mutableStateOf(false) }

    val tags = listOf("Genel", "Malzeme", "Yetenekli", "Derse Katılım", "Veli Görüşmesi")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Notu Düzenle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatDate(note.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.take(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.drop(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Öğretmen Gözlemi / Not") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (noteText.isBlank()) {
                                Toast.makeText(context, "Not alanı boş bırakılamaz", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isSaving = true
                            scope.launch {
                                repository.updateStudentNote(note, noteText, selectedTag)
                                isSaving = false
                                Toast.makeText(context, "Not güncellendi", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mevcut bir çalışmaya tıklandığında açılan Düzenleme ve Değişiklik Diyaloğu
 */
@Composable
fun EditArtworkDialog(
    artwork: ArtworkEntity,
    repository: StudentRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(artwork.title) }
    var selectedTag by remember { mutableStateOf(artwork.techniqueTag) }
    var evaluationNote by remember { mutableStateOf(artwork.evaluationNote) }
    var currentImagePath by remember { mutableStateOf(artwork.imagePath) }
    var newSelectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var removeExistingPhoto by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val tags = listOf("Karakalem", "Sulu Boya", "Ebru", "Akrilik", "Pastel", "Serbest")

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            newSelectedImageUri = tempCameraUri
            removeExistingPhoto = false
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
            Toast.makeText(context, "Kamera izni verilmedi.", Toast.LENGTH_SHORT).show()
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

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            newSelectedImageUri = uri
            removeExistingPhoto = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Çalışmayı Düzenle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Çalışmayı Sil", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Text(formatDate(artwork.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))

                // Görsel Önizleme ve Değiştirme
                val hasPhoto = (newSelectedImageUri != null || (currentImagePath != null && !removeExistingPhoto))
                if (hasPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        if (newSelectedImageUri != null) {
                            AsyncImage(
                                model = newSelectedImageUri,
                                contentDescription = "Yeni Görsel",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (currentImagePath != null && File(currentImagePath!!).exists()) {
                            AsyncImage(
                                model = File(currentImagePath!!),
                                contentDescription = "Mevcut Görsel",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Fotoğrafı Kaldır butonu
                        IconButton(
                            onClick = {
                                newSelectedImageUri = null
                                removeExistingPhoto = true
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Fotoğrafı Kaldır", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Fotoğraf Ekle / Değiştir Butonları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { launchCamera() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasPhoto) "Kamerayla Değiştir" else "Kamerayla Çek", style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasPhoto) "Galeriden Değiştir" else "Galeriden Seç", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Çalışma Başlığı") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))

                Text("Teknik:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.take(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.drop(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = evaluationNote,
                    onValueChange = { evaluationNote = it },
                    label = { Text("Öğretmen Değerlendirmesi / Notu") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            isSaving = true
                            scope.launch {
                                repository.updateArtwork(
                                    artwork = artwork,
                                    newTitle = title,
                                    newTechniqueTag = selectedTag,
                                    newEvaluationNote = evaluationNote,
                                    newImageUri = newSelectedImageUri,
                                    removePhoto = removeExistingPhoto
                                )
                                isSaving = false
                                Toast.makeText(context, "Değişiklikler kaydedildi", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Çalışmayı Sil") },
            text = { Text("Bu çalışmayı kalıcı olarak silmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteArtwork(artwork)
                            Toast.makeText(context, "Çalışma silindi", Toast.LENGTH_SHORT).show()
                            showDeleteConfirm = false
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
fun AddArtworkDialog(
    studentId: Long,
    repository: StudentRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Karakalem") }
    var evaluationNote by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val tags = listOf("Karakalem", "Sulu Boya", "Ebru", "Akrilik", "Pastel", "Serbest")

    // Kamera ile Çalışma Fotoğrafı Çekme
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImageUri = tempCameraUri
        }
    }

    // Kamera İzni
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

    // Galeriden Seçme
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) selectedImageUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Yeni Çalışma Kaydet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Fotoğraf eklemek isteğe bağlıdır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                // Görsel Önizleme ve Kamera/Galeri Butonları
                if (selectedImageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Seçilen Görsel",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { selectedImageUri = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Kaldır", tint = Color.White)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kamerayla Çek")
                        }

                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Galeriden Seç")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Çalışma Başlığı (Örn: Natürmort)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))

                Text("Teknik:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.take(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.drop(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = evaluationNote,
                    onValueChange = { evaluationNote = it },
                    label = { Text("Öğretmen Değerlendirmesi / Notu") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            isSaving = true
                            scope.launch {
                                val success = repository.addArtwork(
                                    studentId = studentId,
                                    sourceUri = selectedImageUri,
                                    title = title,
                                    techniqueTag = selectedTag,
                                    evaluationNote = evaluationNote,
                                    semester = 1
                                )
                                isSaving = false
                                if (success) {
                                    Toast.makeText(context, "Çalışma kaydedildi!", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } else {
                                    Toast.makeText(context, "Kaydedilirken hata oluştu", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        } else {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddNoteDialog(
    studentId: Long,
    repository: StudentRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var noteText by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Genel") }
    val tags = listOf("Genel", "Malzeme", "Yetenekli", "Derse Katılım", "Veli Görüşmesi")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Öğretmen Gözlem Notu",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.take(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.drop(3).forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Serbest notunuzu girin...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (noteText.isBlank()) return@Button
                            scope.launch {
                                repository.addStudentNote(studentId, noteText, selectedTag)
                                Toast.makeText(context, "Not kaydedildi", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        }
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("tr"))
    return sdf.format(Date(timestamp))
}
