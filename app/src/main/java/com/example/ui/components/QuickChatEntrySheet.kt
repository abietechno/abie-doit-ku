package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryEntity
import com.example.data.FamilyMemberEntity
import com.example.data.FormatUtils
import com.example.data.PocketEntity
import com.example.data.QuickChatParser
import com.example.data.TransactionType
import com.example.ui.theme.DoItTheme
import com.example.ui.theme.JagoNavy
import com.example.ui.theme.PlusJakartaSansFontFamily
import java.util.UUID

sealed class ChatEntryMessage(val id: String = UUID.randomUUID().toString()) {
    data class AssistantText(val text: String) : ChatEntryMessage()
    data class UserText(val text: String) : ChatEntryMessage()
    data class DraftProposal(
        val draftId: String = UUID.randomUUID().toString(),
        val note: String,
        val amount: Long,
        val type: TransactionType,
        val selectedCategoryId: String?,
        val suggestedCategoryId: String?,
        val selectedPocketId: String,
        val selectedMemberName: String,
        val isSubmitted: Boolean = false,
        val isCancelled: Boolean = false
    ) : ChatEntryMessage()
    data class SavedReceipt(
        val note: String,
        val amount: Long,
        val type: TransactionType,
        val categoryName: String,
        val pocketName: String,
        val memberName: String
    ) : ChatEntryMessage()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickChatEntrySheet(
    initialPrompt: String = "",
    categories: List<CategoryEntity>,
    pockets: List<PocketEntity>,
    members: List<FamilyMemberEntity>,
    onDismiss: () -> Unit,
    onSubmitTransaction: (
        dateIso: String,
        type: TransactionType,
        amount: Long,
        category: CategoryEntity,
        pocket: PocketEntity,
        memberName: String,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf<ChatEntryMessage>(
            ChatEntryMessage.AssistantText("Contoh: ngopi, 15rb  •  pulse gaji, 2jt")
        )
    }

    fun sendMessage(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        messages.add(ChatEntryMessage.UserText(text))
        inputText = ""

        val parsed = QuickChatParser.parse(text, categories)
        if (parsed == null) {
            messages.add(
                ChatEntryMessage.AssistantText("Sertakan nominal, mis. kopi, 15rb")
            )
        } else {
            val defaultPocketId = pockets.firstOrNull()?.id.orEmpty()
            val defaultMember = members.firstOrNull()?.name ?: "Ayah"
            messages.add(
                ChatEntryMessage.DraftProposal(
                    note = parsed.note,
                    amount = parsed.amount,
                    type = parsed.detectedType,
                    selectedCategoryId = parsed.suggestedCategoryId,
                    suggestedCategoryId = parsed.suggestedCategoryId,
                    selectedPocketId = defaultPocketId,
                    selectedMemberName = defaultMember
                )
            )
        }
    }

    // If launched from a quick suggestion chip on Home, send immediately
    LaunchedEffect(initialPrompt) {
        if (initialPrompt.isNotBlank() && messages.size == 1) {
            sendMessage(initialPrompt)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Cupertino Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (DoItTheme.colors.isDark) 0.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(DoItTheme.colors.amberAccent, DoItTheme.colors.cyanAccent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Asisten Catat Cepat",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Catat Cepat",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("chat_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { it / 3 }
                    ) {
                        when (msg) {
                            is ChatEntryMessage.AssistantText -> AssistantTextBubble(msg.text)
                            is ChatEntryMessage.UserText -> UserTextBubble(msg.text)
                            is ChatEntryMessage.SavedReceipt -> SavedReceiptBubble(msg)
                            is ChatEntryMessage.DraftProposal -> DraftProposalBubble(
                                draft = msg,
                                categories = categories,
                                pockets = pockets,
                                members = members,
                                onToggleType = {
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        val nextType = if (msg.type == TransactionType.EXPENSE) TransactionType.INCOME else TransactionType.EXPENSE
                                        val newSuggest = QuickChatParser.suggestCategoryId(
                                            msg.note.lowercase(),
                                            msg.note.lowercase(),
                                            nextType,
                                            categories
                                        )
                                        messages[idx] = msg.copy(
                                            type = nextType,
                                            selectedCategoryId = newSuggest,
                                            suggestedCategoryId = newSuggest
                                        )
                                    }
                                },
                                onSelectCategory = { catId ->
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        messages[idx] = msg.copy(selectedCategoryId = catId)
                                    }
                                },
                                onSelectPocket = { pocketId ->
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        messages[idx] = msg.copy(selectedPocketId = pocketId)
                                    }
                                },
                                onSelectMember = { memberName ->
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        messages[idx] = msg.copy(selectedMemberName = memberName)
                                    }
                                },
                                onCancel = {
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        messages[idx] = msg.copy(isCancelled = true)
                                        messages.add(ChatEntryMessage.AssistantText("Dibatalkan."))
                                    }
                                },
                                onSubmit = {
                                    val cat = categories.firstOrNull { it.id == msg.selectedCategoryId } ?: return@DraftProposalBubble
                                    val pocket = pockets.firstOrNull { it.id == msg.selectedPocketId } ?: pockets.firstOrNull() ?: return@DraftProposalBubble
                                    onSubmitTransaction(
                                        FormatUtils.todayIso(),
                                        msg.type,
                                        msg.amount,
                                        cat,
                                        pocket,
                                        msg.selectedMemberName,
                                        msg.note
                                    )
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx >= 0) {
                                        messages[idx] = msg.copy(isSubmitted = true)
                                    }
                                    messages.add(
                                        ChatEntryMessage.SavedReceipt(
                                            note = msg.note,
                                            amount = msg.amount,
                                            type = msg.type,
                                            categoryName = cat.name,
                                            pocketName = pocket.name,
                                            memberName = msg.selectedMemberName
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Chat Input Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, DoItTheme.colors.subtleDivider)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                "Ketik catatan & nominal…",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                            focusedBorderColor = DoItTheme.colors.amberAccent,
                            unfocusedBorderColor = DoItTheme.colors.cardBorder
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage(inputText) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    val canSend = inputText.isNotBlank()
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_button")
                            .clip(CircleShape)
                            .clickable(enabled = canSend) { sendMessage(inputText) },
                        color = if (canSend) DoItTheme.colors.amberAccent else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim",
                                tint = if (canSend) JagoNavy else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantTextBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            border = BorderStroke(0.75.dp, DoItTheme.colors.cardBorder),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }
    }
}

@Composable
private fun UserTextBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = JagoNavy,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftProposalBubble(
    draft: ChatEntryMessage.DraftProposal,
    categories: List<CategoryEntity>,
    pockets: List<PocketEntity>,
    members: List<FamilyMemberEntity>,
    onToggleType: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectPocket: (String) -> Unit,
    onSelectMember: (String) -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit
) {
    val isIncome = draft.type == TransactionType.INCOME
    val typeAccent = if (isIncome) DoItTheme.colors.income else DoItTheme.colors.expense
    val availableCats = remember(categories, draft.type, draft.suggestedCategoryId) {
        categories
            .filter { TransactionType.fromRaw(it.type) == draft.type }
            .sortedByDescending { it.id == draft.suggestedCategoryId }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp),
        border = BorderStroke(1.dp, if (draft.isSubmitted || draft.isCancelled) DoItTheme.colors.cardBorder else typeAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(0.95f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Summary header + Toggle Income/Expense
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = typeAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !draft.isSubmitted && !draft.isCancelled, onClick = onToggleType)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = draft.type.labelId,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = typeAccent
                        )
                        if (!draft.isSubmitted && !draft.isCancelled) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Ubah tipe", tint = typeAccent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Text(
                    text = FormatUtils.formatRupiah(draft.amount, showSign = isIncome),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = typeAccent
                )
            }

            Text(
                text = draft.note,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!draft.isSubmitted && !draft.isCancelled) {
                // Interactive Category Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCats.forEach { cat ->
                        val selected = cat.id == draft.selectedCategoryId
                        val catColor = VisualCatalog.colorFor(cat.colorKey)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectCategory(cat.id) },
                            color = if (selected) catColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = if (cat.id == draft.suggestedCategoryId && !selected) {
                                BorderStroke(1.dp, catColor.copy(alpha = 0.65f))
                            } else null,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = VisualCatalog.iconFor(cat.iconKey),
                                    contentDescription = cat.name,
                                    tint = if (selected) Color.White else catColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Compact Pocket + Member selector
                if (pockets.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(pockets, key = { "cp_${it.id}" }) { p ->
                            val selected = p.id == draft.selectedPocketId
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectPocket(p.id) },
                                color = if (selected) DoItTheme.colors.cyanAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(0.75.dp, if (selected) DoItTheme.colors.cyanAccent else DoItTheme.colors.cardBorder),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) DoItTheme.colors.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        items(members, key = { "cm_${it.id}" }) { m ->
                            val selected = m.name == draft.selectedMemberName
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectMember(m.name) },
                                color = if (selected) DoItTheme.colors.amberAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(0.75.dp, if (selected) DoItTheme.colors.amberAccent else DoItTheme.colors.cardBorder),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = m.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Submit & Cancel Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable(onClick = onCancel),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Batal",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = onSubmit,
                        enabled = draft.selectedCategoryId != null,
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = typeAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("chat_submit_tx_button")
                    ) {
                        Text(
                            text = if (draft.selectedCategoryId != null) {
                                "Simpan ke ${draft.type.labelId}"
                            } else {
                                "Pilih kategori dulu"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedReceiptBubble(receipt: ChatEntryMessage.SavedReceipt) {
    val isIncome = receipt.type == TransactionType.INCOME
    val accent = if (isIncome) DoItTheme.colors.income else DoItTheme.colors.expense

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Tersimpan",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Tersimpan • ${receipt.categoryName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = "${receipt.note} • ${FormatUtils.formatRupiah(receipt.amount, showSign = isIncome)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
