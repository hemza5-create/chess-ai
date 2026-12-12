package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.components.ChessBoardView
import com.example.ui.components.PromotionPickerDialog
import com.example.ui.theme.BoardColors
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CloudMint
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanGlassBg
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassPillDark
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnElectricCyan
import com.example.viewmodel.FriendRoomUiState

@Composable
fun FriendMatchScreen(
    state: FriendRoomUiState,
    isSignedIn: Boolean,
    isArabic: Boolean,
    boardColors: BoardColors,
    onSignInClick: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onShareRoomCode: (String) -> Unit,
    onSquareTap: (Square) -> Unit,
    onPromotionSelected: (PieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onResignOrCancel: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var joinCodeInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 580.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isSignedIn) {
                // Auth Gate Card for Real-Time Multiplayer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassCardBg)
                        .border(1.dp, GoldBorder, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isArabic) "اللعب المباشر مع صديق عبر Firebase" else "Live Friend Match via Firebase",
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) {
                            "سجّل دخولك بحساب Google لإنشاء كود غرفة فريد ومزامنة النقلات لحظياً بينك وبين صديقك."
                        } else {
                            "Sign in with Google to generate a unique room code and sync chess moves live with your friend."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onSignInClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("friend_match_signin_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "تسجيل الدخول بحساب Google" else "Sign in with Google",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                return@Column
            }

            val room = state.activeRoom

            if (room == null) {
                // LOBBY: Create Room OR Join by Code
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassCardBg)
                        .border(1.dp, GoldBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = if (isArabic) "إنشاء غرفة لعب جديدة" else "Create a New Match Room",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Text(
                                text = if (isArabic) "ستلعب بالقطع البيضاء ويُنشأ لك كود فريد للمشاركة" else "You play White and get a unique shareable code",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onCreateRoom,
                        enabled = !state.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnElectricCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_friend_room_button")
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = OnElectricCyan
                            )
                        } else {
                            Icon(Icons.Filled.Groups, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "إنشاء كود غرفة جديد" else "Generate Room Code",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Join Existing Room Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassCardBg)
                        .border(1.dp, CyanBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MeetingRoom,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = if (isArabic) "انضمام إلى غرفة صديق" else "Join a Friend's Room",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText
                            )
                            Text(
                                text = if (isArabic) "أدخل الكود المكوّن من 6 أحرف للعب مباشرة بالقطع السوداء" else "Enter the 6-character code to join as Black",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { raw ->
                                joinCodeInput = raw.uppercase()
                                    .filter { it in 'A'..'Z' || it in '2'..'9' }
                                    .take(6)
                            },
                            placeholder = { Text("DZ7K9P", fontFamily = MonoFontFamily) },
                            label = { Text(if (isArabic) "كود الغرفة (6 رموز)" else "Room Code (6 chars)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("join_room_code_input")
                        )
                    }

                    FilledTonalButton(
                        onClick = { onJoinRoom(joinCodeInput) },
                        enabled = !state.isBusy && joinCodeInput.length == 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("join_friend_room_button")
                    ) {
                        Text(
                            text = if (isArabic) "انضم للغرفة الآن" else "Join Match Now",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                // ACTIVE LIVE ROOM VIEW
                val isMyTurn = room.status == "PLAYING" &&
                    ((room.turnColor == "WHITE" && state.myColor == PieceColor.WHITE) ||
                        (room.turnColor == "BLACK" && state.myColor == PieceColor.BLACK))

                // Room Code & Share Header Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassCardBg)
                        .border(1.2.dp, GoldBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (room.status == "PLAYING") CloudMint else BurnishedGold)
                            )
                            Text(
                                text = when (room.status) {
                                    "WAITING" -> if (isArabic) "بانتظار انضمام صديقك..." else "Waiting for friend..."
                                    "PLAYING" -> if (isArabic) "مباراة مباشرة عبر Firebase" else "Live Firebase Sync"
                                    "WHITE_WIN" -> if (isArabic) "انتهت المباراة — فاز الأبيض" else "White Wins!"
                                    "BLACK_WIN" -> if (isArabic) "انتهت المباراة — فاز الأسود" else "Black Wins!"
                                    "DRAW" -> if (isArabic) "انتهت المباراة بالتعادل" else "Match Draw"
                                    else -> if (isArabic) "انتهت الغرفة" else "Room Closed"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (room.status == "PLAYING") CloudMint else BurnishedGold
                            )
                        }

                        // Unique 6-char room code pill + Copy + Share
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GlassPillDark,
                                    modifier = Modifier.border(1.dp, CyanBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Text(
                                        text = room.roomCode,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 2.sp,
                                        color = ElectricCyan,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("active_room_code_text")
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(room.roomCode))
                                    copiedNotice = true
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("copy_room_code_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الكود", tint = IvoryText)
                            }
                            IconButton(
                                onClick = { onShareRoomCode(room.roomCode) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("share_room_code_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "مشاركة الغرفة", tint = BurnishedGold)
                            }
                        }
                    }

                    if (copiedNotice) {
                        Text(
                            text = if (isArabic) "تم نسخ الكود (${room.roomCode}) — أرسله لصديقك!" else "Code copied!",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudMint
                        )
                    }

                    // Share invitation full button while waiting
                    if (room.status == "WAITING") {
                        Button(
                            onClick = { onShareRoomCode(room.roomCode) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanGlassBg,
                                contentColor = IvoryText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .border(1.dp, CyanBorder, RoundedCornerShape(12.dp))
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "مشاركة كود الدعوة مع صديقك" else "Share Invite Code")
                        }
                    }
                }

                // Players & Turn Indicator Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardBg)
                        .border(1.dp, if (isMyTurn) ElectricCyan else GlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "♔ ${room.hostName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (room.turnColor == "WHITE") ElectricCyan else IvoryText
                        )
                        Text(
                            text = "♚ ${room.guestName ?: if (isArabic) "بانتظار الصديق..." else "Waiting..."}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (room.turnColor == "BLACK") ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMyTurn) CyanGlassBg else GlassPillDark
                    ) {
                        Text(
                            text = when {
                                room.status == "WAITING" -> if (isArabic) "جاهز للبدء" else "Waiting"
                                room.status != "PLAYING" -> if (isArabic) "انتهت" else "Finished"
                                isMyTurn -> if (isArabic) "دورك الآن!" else "Your Turn!"
                                else -> if (isArabic) "دور صديقك..." else "Friend's Turn"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isMyTurn) ElectricCyan else BurnishedGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Live Synchronized Chessboard (White at bottom for Host, Black at bottom for Guest)
                ChessBoardView(
                    position = state.position,
                    boardColors = boardColors,
                    flipped = state.myColor == PieceColor.BLACK,
                    selectedSquare = state.selectedSquare,
                    legalTargets = state.legalTargets,
                    lastMove = state.lastMove,
                    interactive = isMyTurn && !state.isBusy,
                    onSquareTap = onSquareTap,
                    modifier = Modifier.fillMaxWidth()
                )

                // Move history strip
                if (room.pgnMoves.isNotEmpty()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassCardBg)
                                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            room.pgnMoves.chunked(2).forEachIndexed { idx, pair ->
                                Text(
                                    text = "${idx + 1}. ${pair.joinToString(" ")}",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    color = IvoryText
                                )
                            }
                        }
                    }
                }

                // Room Action Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (room.status == "WAITING" || room.status == "PLAYING") {
                        OutlinedButton(
                            onClick = onResignOrCancel,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("resign_friend_match_button")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (room.status == "WAITING") {
                                    if (isArabic) "إلغاء الغرفة" else "Cancel Room"
                                } else {
                                    if (isArabic) "استسلام" else "Resign"
                                }
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onLeaveRoom,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("leave_friend_room_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "خروج من الغرفة" else "Leave Room")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (state.pendingPromotion != null) {
        PromotionPickerDialog(
            color = state.myColor,
            onSelect = onPromotionSelected,
            onDismiss = onDismissPromotion
        )
    }
}
