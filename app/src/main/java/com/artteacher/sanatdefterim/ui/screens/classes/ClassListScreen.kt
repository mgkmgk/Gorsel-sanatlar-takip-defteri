package com.artteacher.sanatdefterim.ui.screens.classes

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import coil.compose.AsyncImage
import com.artteacher.sanatdefterim.SanatDefterimApp
import com.artteacher.sanatdefterim.data.local.entity.ClassEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentEntity
import com.artteacher.sanatdefterim.data.repository.StudentRepository
import com.artteacher.sanatdefterim.util.BackupManager
import com.artteacher.sanatdefterim.util.PrintHelper
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassListScreen(
    repository: StudentRepository,
    onNavigateToOcr: (classId: Long) -> Unit,
    onNavigateToStudent: (studentId: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val classes by repository.getAllClasses().collectAsState(initial = emptyList())
    var selectedClassId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(classes) {
        if (selectedClassId == null && classes.isNotEmpty()) {
            selectedClassId = classes.first().id
        }
    }

    val students by remember(selectedClassId) {
        if (selectedClassId != null) {
            repository.getStudentsByClass(selectedClassId!!)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }
    var studentToEdit by remember { mutableStateOf<StudentEntity?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var isBackingUp by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var selectedRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    val restorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedRestoreUri = uri
            showRestoreConfirmDialog = true
        }
    }

    val filteredStudents = remember(students, searchQuery) {
        if (searchQuery.isBlank()) {
            students
        } else {
            students.filter {
                it.fullName.contains(searchQuery, ignoreCase = true) ||
                        it.studentNumber.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Görsel Sanatlar", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("Görsel Sanatlar & Resim Dersi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                actions = {
                    // Sınıf Listesini Yazdır / PDF Yap Butonu
                    if (selectedClassId != null && students.isNotEmpty()) {
                        val currentClass = classes.find { it.id == selectedClassId }
                        IconButton(onClick = {
                            if (currentClass != null) {
                                PrintHelper.printClassList(
                                    context = context,
                                    className = currentClass.name,
                                    academicYear = currentClass.academicYear,
                                    students = students
                                )
                            }
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "Listeyi Yazdır / PDF Yap")
                        }
                    }

                    IconButton(onClick = { showAddClassDialog = true }) {
                        Icon(Icons.Default.AddBusiness, contentDescription = "Sınıf Ekle")
                    }

                    // Yedekleme & Geri Yükleme Menüsü
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Daha Fazla")
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("💾 Yedek Al (Drive / WhatsApp)") },
                                onClick = {
                                    showMenu = false
                                    isBackingUp = true
                                    scope.launch {
                                        val app = context.applicationContext as SanatDefterimApp
                                        val zip = BackupManager.createBackupZip(context, app.database)
                                        isBackingUp = false
                                        if (zip != null) {
                                            BackupManager.shareBackupZip(context, zip)
                                        } else {
                                            Toast.makeText(context, "Yedek oluşturulurken hata oluştu", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                                }
                            )

                            DropdownMenuItem(
                                text = { Text("📥 Yedeği Geri Yükle") },
                                onClick = {
                                    showMenu = false
                                    restorePickerLauncher.launch(
                                        arrayOf("application/zip", "application/octet-stream", "*/*")
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                                }
                            )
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
        ) {
            // Sınıf Sekmeleri (Örn: 9/A, 10/B)
            if (classes.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = classes.indexOfFirst { it.id == selectedClassId }.coerceAtLeast(0),
                    edgePadding = 16.dp
                ) {
                    classes.forEach { classEntity ->
                        Tab(
                            selected = classEntity.id == selectedClassId,
                            onClick = { selectedClassId = classEntity.id },
                            text = { Text(classEntity.name, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Henüz bir sınıf eklenmedi.", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { showAddClassDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("İlk Sınıfı Ekle (Örn: 9/A)")
                        }
                    }
                }
            }

            if (selectedClassId != null) {
                // Arama ve İşlem Butonları Barı
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Öğrenci adı veya numarası ara...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateToOcr(selectedClassId!!) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Listeden Aktar")
                        }

                        OutlinedButton(
                            onClick = { showAddStudentDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Öğrenci Ekle")
                        }
                    }
                }

                // Öğrenci Listesi
                if (filteredStudents.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (students.isEmpty())
                                "Bu sınıfta kayıtlı öğrenci yok.\nYukarıdaki 'Listeden Aktar' butonuyla e-Okul PDF veya kâğıt liste fotoğrafından tek seferde ekleyebilirsiniz!"
                            else
                                "Aramanızla eşleşen öğrenci bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredStudents) { student ->
                            StudentRowCard(
                                student = student,
                                onClick = { onNavigateToStudent(student.id) },
                                onEdit = { studentToEdit = student },
                                onDelete = { studentToDelete = student }
                            )
                        }
                    }
                }
            }
        }
    }

    // Öğrenci Düzeltme (Düzenleme) Diyaloğu
    if (studentToEdit != null) {
        var editNo by remember(studentToEdit) { mutableStateOf(studentToEdit!!.studentNumber) }
        var editName by remember(studentToEdit) { mutableStateOf(studentToEdit!!.fullName) }

        Dialog(onDismissRequest = { studentToEdit = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Öğrenci Bilgilerini Düzenle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                        TextButton(onClick = { studentToEdit = null }) { Text("İptal") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editName.isNotBlank()) {
                                    scope.launch {
                                        repository.updateStudentInfo(studentToEdit!!, editNo, editName)
                                        Toast.makeText(context, "Öğrenci bilgileri güncellendi", Toast.LENGTH_SHORT).show()
                                        studentToEdit = null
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

    // Öğrenci Silme Onay Penceresi
    if (studentToDelete != null) {
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("Öğrenciyi Sil") },
            text = { Text("${studentToDelete!!.fullName} (${studentToDelete!!.studentNumber}) adlı öğrenciyi silmek istediğinize emin misiniz? Bu öğrencinin tüm çalışmaları ve notları silinecektir.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteStudent(studentToDelete!!)
                            Toast.makeText(context, "${studentToDelete!!.fullName} silindi", Toast.LENGTH_SHORT).show()
                            studentToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    // Yedekleme İşlemi İlerleme Göstergesi
    if (isBackingUp) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Yedek paketi hazırlanıyor (veritabanı + fotoğraflar)...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    // Geri Yükleme İşlemi İlerleme Göstergesi
    if (isRestoring) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Yedek geri yükleniyor, lütfen bekleyin...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    // Yedeği Geri Yükleme Onay Penceresi
    if (showRestoreConfirmDialog && selectedRestoreUri != null) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text("Yedek Geri Yüklensin mi?") },
            text = { Text("Seçtiğiniz yedek dosyasındaki sınıflar, öğrenciler, notlar ve fotoğraflar uygulamaya yüklenecektir. Devam etmek istiyor musunuz?") },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        isRestoring = true
                        scope.launch {
                            val success = BackupManager.restoreBackupZip(context, selectedRestoreUri!!)
                            isRestoring = false
                            if (success) {
                                Toast.makeText(context, "Yedek başarıyla yüklendi!", Toast.LENGTH_LONG).show()
                                (context as? Activity)?.recreate()
                            } else {
                                Toast.makeText(context, "Yedek dosyası açılamadı veya geçersiz format.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Evet, Geri Yükle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    // Yeni Sınıf Ekleme Diyaloğu
    if (showAddClassDialog) {
        var className by remember { mutableStateOf("") }
        var academicYear by remember { mutableStateOf("2026-2027") }

        Dialog(onDismissRequest = { showAddClassDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Yeni Sınıf Ekle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Sınıf Adı (Örn: 9/A, 10/B)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it },
                        label = { Text("Eğitim Öğretim Yılı") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddClassDialog = false }) { Text("İptal") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (className.isNotBlank()) {
                                    scope.launch {
                                        val newId = repository.createClass(className.trim(), academicYear.trim())
                                        selectedClassId = newId
                                        showAddClassDialog = false
                                        Toast.makeText(context, "$className oluşturuldu", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Text("Oluştur")
                        }
                    }
                }
            }
        }
    }

    // Manuel Tek Öğrenci Ekleme Diyaloğu
    if (showAddStudentDialog && selectedClassId != null) {
        var studentNumber by remember { mutableStateOf("") }
        var fullName by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddStudentDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Yeni Öğrenci Ekle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = studentNumber,
                        onValueChange = { studentNumber = it },
                        label = { Text("Öğrenci Numarası (Örn: 2708)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Adı Soyadı") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddStudentDialog = false }) { Text("İptal") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (fullName.isNotBlank()) {
                                    scope.launch {
                                        repository.addStudent(selectedClassId!!, studentNumber.trim(), fullName.trim())
                                        showAddStudentDialog = false
                                        Toast.makeText(context, "$fullName eklendi", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Text("Ekle")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentRowCard(
    student: StudentEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (student.avatarUri != null && File(student.avatarUri).exists()) {
                    AsyncImage(
                        model = File(student.avatarUri),
                        contentDescription = "Avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    val initials = student.fullName.split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                    Text(
                        text = initials.ifBlank { "Ö" },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (student.studentNumber.isNotBlank()) "No: ${student.studentNumber}" else "Numarasız",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (student.studentNumber.isNotBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
            }

            // Düzenle Butonu (Kalem İkonu)
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Düzenle",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Silme Butonu (Çöp Kutusu İkonu)
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Detay",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
