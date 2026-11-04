package ui.postgres

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import data.db.ConnectionStatus
import data.db.DbItem
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.utils.MvvmScreen

class PostgresDBScreen : Screen {
    private val viewModel = PostgresViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        MvvmScreen(
            viewModel = viewModel
        ) { viewModel, uiState ->
            PostgresScreenContent(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { navigator?.pop() }
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PostgresScreenContent(
        viewModel: PostgresViewModel,
        uiState: PostgresUiState,
        onBack: () -> Unit = {}
    ) {
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "PostgreSQL DB Example",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.width(12.dp))

                            val (badgeBg, badgeText) = remember(uiState) {
                                when (val st = uiState.connectionStatus) {
                                    is ConnectionStatus.Connected -> {
                                        if (st.isDemo) (Color(0xFF2E7D32) to "Demo Mode")
                                        else (Color(0xFF1B5E20) to "Connected to PG")
                                    }
                                    is ConnectionStatus.Connecting -> (Color(0xFFE65100) to "Connecting...")
                                    is ConnectionStatus.Error -> (Color(0xFFB71C1C) to "Connection Error")
                                    ConnectionStatus.Disconnected -> (Color(0xFF616161) to "Disconnected")
                                }
                            }
                            Text(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                text = badgeText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 16.sp,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    },
                    actions = {
                        if (uiState.connectionStatus is ConnectionStatus.Connected) {
                            IconButton(
                                onClick = { viewModel.fetchItems() },
                                enabled = !uiState.isLoadingList
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh list",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.toggleSettings() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = if (uiState.showSettings) "Hide Settings" else "DB Settings",
                                fontSize = 12.sp
                            )
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AnimatedVisibility(
                    visible = uiState.showSettings ||
                        uiState.connectionStatus is ConnectionStatus.Disconnected ||
                        uiState.connectionStatus is ConnectionStatus.Error
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "PostgreSQL Connection Parameters",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.host,
                                    onValueChange = viewModel::onHostChange,
                                    label = { Text("Host") },
                                    modifier = Modifier.weight(2f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = uiState.port,
                                    onValueChange = viewModel::onPortChange,
                                    label = { Text("Port") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = uiState.database,
                                    onValueChange = viewModel::onDatabaseChange,
                                    label = { Text("Database") },
                                    modifier = Modifier.weight(1.5f),
                                    singleLine = true
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.user,
                                    onValueChange = viewModel::onUserChange,
                                    label = { Text("Username") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = uiState.password,
                                    onValueChange = viewModel::onPasswordChange,
                                    label = { Text("Password") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { viewModel.connect() },
                                    enabled = uiState.connectionStatus !is ConnectionStatus.Connecting,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    if (uiState.connectionStatus is ConnectionStatus.Connecting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Connecting...")
                                    } else {
                                        Text("Connect to PostgreSQL")
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.enableDemoMode() },
                                    enabled = uiState.connectionStatus !is ConnectionStatus.Connecting
                                ) {
                                    Text("Demo Mode (no server)")
                                }

                                if (uiState.connectionStatus is ConnectionStatus.Connected) {
                                    OutlinedButton(
                                        onClick = { viewModel.disconnect() }
                                    ) {
                                        Text("Disconnect", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            if (uiState.connectionStatus is ConnectionStatus.Connected) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Active connection: ${uiState.connectionStatus.info}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }
                    }
                }
                if (uiState.errorMessage != null || uiState.connectionStatus is ConnectionStatus.Error) {
                    val msg = uiState.errorMessage ?: (uiState.connectionStatus as ConnectionStatus.Error).message
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Error:",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828),
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = msg,
                                    color = Color(0xFFB71C1C),
                                    fontSize = 12.sp
                                )
                            }
                            if (uiState.connectionStatus is ConnectionStatus.Error) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.enableDemoMode() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Try Demo Mode", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        uiState.connectionStatus is ConnectionStatus.Disconnected -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Database not connected",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Specify connection parameters above or launch demo mode.",
                                        fontSize = 14.sp,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Button(onClick = { viewModel.connect() }) {
                                            Text("Connect to PostgreSQL")
                                        }
                                        OutlinedButton(onClick = { viewModel.enableDemoMode() }) {
                                            Text("Launch Demo Mode")
                                        }
                                    }
                                }
                            }
                        }

                        uiState.isLoadingList && uiState.items.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Loading rows from database...", color = Color.Gray)
                                }
                            }
                        }

                        uiState.items.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "No records in the database table yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Enter text in the input field below and click 'Add to DB'.",
                                        fontSize = 13.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        else -> {
                            val isConnected = uiState.connectionStatus is ConnectionStatus.Connected
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 16.dp),
                                    state = listState,
                                    contentPadding = PaddingValues(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(uiState.items, key = { it.id }) { item ->
                                        DbRowItemCard(
                                            item = item,
                                            isDeleting = uiState.deletingId == item.id,
                                            enabled = isConnected,
                                            onDelete = { viewModel.deleteItem(item.id) }
                                        )
                                    }
                                }

                                VerticalScrollbar(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight(),
                                    adapter = rememberScrollbarAdapter(listState)
                                )
                            }
                        }
                    }
                }
                val isConnected = uiState.connectionStatus is ConnectionStatus.Connected
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.inputText,
                            onValueChange = viewModel::onInputTextChange,
                            modifier = Modifier
                                .weight(1f)
                                .onKeyEvent {
                                    if (it.key == Key.Enter && it.type == KeyEventType.KeyUp) {
                                        viewModel.addItem {
                                            if (uiState.items.isNotEmpty()) {
                                                coroutineScope.launch {
                                                    listState.animateScrollToItem(uiState.items.size - 1)
                                                }
                                            }
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                },
                            placeholder = { Text("Enter text for a new row in DB...") },
                            singleLine = true,
                            enabled = !uiState.isAdding && isConnected,
                            label = { Text("New Record") }
                        )
                        Button(
                            onClick = {
                                viewModel.addItem {
                                    if (uiState.items.isNotEmpty()) {
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(uiState.items.size - 1)
                                        }
                                    }
                                }
                            },
                            enabled = uiState.inputText.trim().isNotEmpty() && !uiState.isAdding && isConnected,
                            modifier = Modifier.height(56.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            if (uiState.isAdding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Adding...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add to DB")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun DbRowItemCard(
        item: DbItem,
        isDeleting: Boolean,
        enabled: Boolean,
        onDelete: () -> Unit
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${item.id}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (item.createdAt.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Created: ${item.createdAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                IconButton(
                    onClick = onDelete,
                    enabled = !isDeleting && enabled
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete row",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun PostgresDBScreenPreview() {
    MaterialTheme {
        PostgresDBScreen().Content()
    }
}
