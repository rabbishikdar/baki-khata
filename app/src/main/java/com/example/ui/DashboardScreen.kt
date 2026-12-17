package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.Customer
import com.example.data.CustomerFilter
import com.example.data.DashboardSummary
import com.example.data.UiState
import com.example.ui.theme.BakiRed
import com.example.ui.theme.BakiRedContainer
import com.example.ui.theme.JomaGreen
import com.example.ui.theme.JomaGreenContainer
import com.example.ui.theme.SmsBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ReminderTemplate
import com.example.util.copyMessageToClipboard
import com.example.util.formatTaka
import com.example.util.launchSmsReminder
import com.example.util.launchWhatsAppReminder
import com.example.util.normalizePhoneForSms

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
  viewModel: BakiViewModel,
  userEmail: String?,
  onCustomerClick: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
  val customersState by viewModel.filteredCustomersState.collectAsStateWithLifecycle()
  val allCustomersState by viewModel.customersState.collectAsStateWithLifecycle()
  val shopProfile by viewModel.shopProfile.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
  val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showAddCustomerSheet by remember { mutableStateOf(false) }
  var editingCustomerForPhone by remember { mutableStateOf<Customer?>(null) }
  var reminderTargetCustomer by remember { mutableStateOf<Customer?>(null) }
  var showShopSettings by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner, viewModel) {
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      viewModel.events.collect { message ->
        snackbarHostState.showSnackbar(message)
      }
    }
  }

  val shopTitle = shopProfile?.shopName?.ifBlank { null }
    ?: stringResource(R.string.default_shop_name)

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = shopTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "ডিজিটাল বাকি খাতা",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        actions = {
          IconButton(
            onClick = { showShopSettings = true },
            modifier = Modifier.testTag("shop_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = "দোকান ও প্রোফাইল সেটিংস",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showAddCustomerSheet = true },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.add_customer), fontWeight = FontWeight.SemiBold) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("add_customer_fab"),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "dashboard_hero") {
          DashboardSummaryCard(summary = summary)
        }

        item(key = "search_and_filters") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = viewModel::onSearchQueryChanged,
              placeholder = { Text(stringResource(R.string.search_customer_hint)) },
              leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = "খুঁজুন")
              },
              trailingIcon = {
                AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                  IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "মুছুন")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("search_customer_input"),
            )

            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(CustomerFilter.entries) { filter ->
                FilterChip(
                  selected = selectedFilter == filter,
                  onClick = { viewModel.onFilterSelected(filter) },
                  label = { Text(filter.labelBn) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  ),
                )
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "গ্রাহক তালিকা",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              val countText = when (val s = customersState) {
                is UiState.Success -> "${s.data.size} জন"
                else -> ""
              }
              if (countText.isNotEmpty()) {
                Text(
                  text = countText,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        when (val state = customersState) {
          is UiState.Loading -> {
            item(key = "loading") {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator()
              }
            }
          }

          is UiState.Error -> {
            item(key = "error") {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = state.message,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }

          is UiState.Success -> {
            if (state.data.isEmpty()) {
              val hasAnyCustomers = (allCustomersState as? UiState.Success)?.data?.isNotEmpty() == true
              item(key = "empty") {
                EmptyCustomerState(
                  isFilteredEmpty = hasAnyCustomers,
                  onAddCustomer = { showAddCustomerSheet = true },
                  onResetFilter = {
                    viewModel.onSearchQueryChanged("")
                    viewModel.onFilterSelected(CustomerFilter.ALL)
                  },
                )
              }
            } else {
              items(
                items = state.data,
                key = { it.id },
              ) { customer ->
                CustomerListCard(
                  customer = customer,
                  onClick = { onCustomerClick(customer.id) },
                  onWhatsAppClick = {
                    val template = if (customer.netBalance > 0.009) {
                      ReminderTemplate.POLITE_DUE
                    } else {
                      ReminderTemplate.SETTLED_THANKS
                    }
                    val msg = template.buildMessage(customer, shopTitle)
                    if (launchWhatsAppReminder(context, customer.phone, msg)) {
                      viewModel.markReminderSent(customer.id)
                      viewModel.emitMessage("WhatsApp-এ তাগাদা খোলা হয়েছে")
                    } else {
                      copyMessageToClipboard(context, msg)
                      viewModel.emitMessage("WhatsApp পাওয়া যায়নি; মেসেজ কপি করা হয়েছে")
                    }
                  },
                  onSmsClick = {
                    val template = if (customer.netBalance > 0.009) {
                      ReminderTemplate.POLITE_DUE
                    } else {
                      ReminderTemplate.SETTLED_THANKS
                    }
                    val msg = template.buildMessage(customer, shopTitle)
                    if (launchSmsReminder(context, customer.phone, msg)) {
                      viewModel.markReminderSent(customer.id)
                      viewModel.emitMessage("SMS অ্যাপ খোলা হয়েছে")
                    } else {
                      copyMessageToClipboard(context, msg)
                      viewModel.emitMessage("SMS অ্যাপ পাওয়া যায়নি; মেসেজ কপি করা হয়েছে")
                    }
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAddCustomerSheet) {
    AddEditCustomerSheet(
      existingCustomer = null,
      isBusy = isMutating,
      onDismiss = { showAddCustomerSheet = false },
      onSave = { name, phone, note, initialBaki ->
        viewModel.addCustomer(name, phone, note, initialBaki) {
          showAddCustomerSheet = false
        }
      },
    )
  }

  val editTarget = editingCustomerForPhone
  if (editTarget != null) {
    AddEditCustomerSheet(
      existingCustomer = editTarget,
      isBusy = isMutating,
      onDismiss = { editingCustomerForPhone = null },
      onSave = { name, phone, note, _ ->
        viewModel.updateCustomerInfo(editTarget.id, name, phone, note) {
          editingCustomerForPhone = null
        }
      },
    )
  }

  val reminderCustomer = reminderTargetCustomer
  if (reminderCustomer != null) {
    ReminderMessageSheet(
      customer = reminderCustomer,
      shopName = shopTitle,
      onDismiss = { reminderTargetCustomer = null },
      onEditCustomerPhone = { editingCustomerForPhone = reminderCustomer },
      onReminderLaunched = { feedback ->
        viewModel.markReminderSent(reminderCustomer.id)
        viewModel.emitMessage(feedback)
      },
    )
  }

  if (showShopSettings) {
    ShopSettingsDialog(
      profile = shopProfile,
      userEmail = userEmail,
      isBusy = isMutating,
      onDismiss = { showShopSettings = false },
      onSaveProfile = { shopName, ownerName, phone ->
        viewModel.saveShopProfile(shopName, ownerName, phone) {
          showShopSettings = false
        }
      },
      onSignOut = {
        showShopSettings = false
        onSignOut()
      },
    )
  }
}

@Composable
private fun DashboardSummaryCard(summary: DashboardSummary) {
  val totalVolume = summary.totalCreditGiven
  val collectedRatio = if (totalVolume > 0.0) {
    (summary.totalCollected / totalVolume).toFloat().coerceIn(0f, 1f)
  } else {
    0f
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dashboard_summary_card"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(
              Color(0xFF075C45),
              Color(0xFF0B4636),
            )
          )
        )
        .drawBehind {
          drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = size.height * 0.65f,
            center = Offset(size.width * 0.92f, size.height * 0.15f),
          )
          drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = 0.08f),
            radius = size.height * 0.40f,
            center = Offset(size.width * 0.1f, size.height * 0.95f),
          )
        }
        .padding(20.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column {
            Text(
              text = stringResource(R.string.total_receivable_label),
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFFA7F3D0),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatTaka(summary.totalReceivable),
              style = MaterialTheme.typography.displaySmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }

          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Group,
                contentDescription = null,
                tint = Color(0xFFFDE68A),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${summary.dueCustomerCount} জন বাকি",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
        }

        if (totalVolume > 0.0) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "আদায়ের হার",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
              )
              Text(
                text = "${(collectedRatio * 100).toInt()}% আদায় হয়েছে",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA7F3D0),
                fontWeight = FontWeight.SemiBold,
              )
            }
            LinearProgressIndicator(
              progress = { collectedRatio },
              color = Color(0xFF34D399),
              trackColor = Color.White.copy(alpha = 0.18f),
              strokeCap = StrokeCap.Round,
              modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DashboardStatPill(
            label = stringResource(R.string.total_collected_label),
            value = formatTaka(summary.totalCollected),
            modifier = Modifier.weight(1f),
          )
          DashboardStatPill(
            label = stringResource(R.string.total_customers_label),
            value = "${summary.totalCustomerCount} জন",
            modifier = Modifier.weight(1f),
          )
          if (summary.totalAdvance > 0.009) {
            DashboardStatPill(
              label = "আগাম জমা",
              value = formatTaka(summary.totalAdvance),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DashboardStatPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.12f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CustomerListCard(
  customer: Customer,
  onClick: () -> Unit,
  onWhatsAppClick: () -> Unit,
  onSmsClick: () -> Unit,
) {
  val isDue = customer.netBalance > 0.009
  val isAdvance = customer.netBalance < -0.009
  val amountColor = when {
    isDue -> BakiRed
    isAdvance -> JomaGreen
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val badgeContainer = when {
    isDue -> BakiRedContainer
    isAdvance -> JomaGreenContainer
    else -> MaterialTheme.colorScheme.surfaceVariant
  }
  val hasPhone = remember(customer.phone) { normalizePhoneForSms(customer.phone) != null }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("customer_card_${customer.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = customer.name.firstOrNull()?.uppercase() ?: "?",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = customer.name,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Phone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = customer.phone.ifBlank { "নম্বর নেই" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier.padding(horizontal = 4.dp),
      ) {
        Surface(
          color = badgeContainer,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = when {
              isDue -> formatTaka(customer.netBalance)
              isAdvance -> formatTaka(-customer.netBalance)
              else -> "৳0"
            },
            style = MaterialTheme.typography.titleSmall,
            color = amountColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = when {
            isDue -> "বাকি আছে"
            isAdvance -> "আগাম জমা"
            else -> "পরিশোধিত"
          },
          style = MaterialTheme.typography.labelSmall,
          color = amountColor,
        )
      }

      if (hasPhone) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onWhatsAppClick,
            modifier = Modifier.testTag("quick_whatsapp_${customer.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Chat,
              contentDescription = "WhatsApp তাগাদা পাঠান",
              tint = WhatsAppGreen,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onSmsClick,
            modifier = Modifier.testTag("quick_sms_${customer.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Sms,
              contentDescription = "SMS তাগাদা পাঠান",
              tint = SmsBlue,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyCustomerState(
  isFilteredEmpty: Boolean,
  onAddCustomer: () -> Unit,
  onResetFilter: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (!isFilteredEmpty) {
        Image(
          painter = painterResource(id = R.drawable.img_khata_hero),
          contentDescription = "বাকি খাতা শুরু করুন",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(16.dp)),
        )
      }
      Text(
        text = if (isFilteredEmpty) "কোনো গ্রাহক পাওয়া যায়নি" else "আপনার বাকি খাতা এখনো খালি",
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
      )
      Text(
        text = if (isFilteredEmpty) {
          "অন্য নাম, নম্বর বা ফিল্টার দিয়ে খুঁজে দেখুন।"
        } else {
          "প্রথম গ্রাহক যোগ করে বাকি ও জমার হিসাব রাখা এবং WhatsApp/SMS-এ তাগাদা পাঠানো শুরু করুন।"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = if (isFilteredEmpty) onResetFilter else onAddCustomer,
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(if (isFilteredEmpty) "সব গ্রাহক দেখুন" else "প্রথম গ্রাহক যোগ করুন")
      }
    }
  }
}
