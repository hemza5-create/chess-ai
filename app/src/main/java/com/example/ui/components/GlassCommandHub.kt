package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.R
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CloudMint
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanGlassBg
import com.example.ui.theme.CyanTextBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.GlassPillDark
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldGlassBg
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnElectricCyan

enum class HubSection(
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector,
    val tag: String
) {
    BOARD_ANALYSIS("الرقعة والتحليل", "Board & Analysis", Icons.Filled.GridView, "tab_board_analysis"),
    COACH("المدرب", "Coach", Icons.Filled.School, "tab_coach"),
    PUZZLES("حل الألغاز", "Puzzles", Icons.Filled.Extension, "tab_puzzles"),
    TRAPS("أفخاخ الشطرنج", "Chess Traps", Icons.Filled.TrackChanges, "tab_traps"),
    TACTICS("تكتيك", "Tactics", Icons.Filled.Bolt, "tab_tactics"),
    BEST_MOVE("أفضل نقلة", "Best Move", Icons.AutoMirrored.Filled.Send, "tab_best_move")
}

/**
 * Top Frosted Glass Command Header Card faithfully reproducing the reference layout:
 * - Brand emblem + "محلل الشطرنج الذكي"
 * - Stockfish UCI • Depth X • Elo Y monospace pill
 * - AI_CHESS lock pill + Language selector pill
 * - Clear Cache amber button + Sign In / Account button
 * - 6-section interactive navigation grid (2x3)
 */
@Composable
fun GlassCommandHeaderCard(
    activeSection: HubSection,
    engineDepth: Int,
    engineElo: String,
    isArabic: Boolean,
    isSignedIn: Boolean,
    userDisplayName: String?,
    isSigningIn: Boolean,
    onSelectSection: (HubSection) -> Unit,
    onEngineBadgeClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onClearCache: () -> Unit,
    onAuthActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: App Emblem + Title (Right aligned in RTL)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_chess_emblem_bg),
                contentDescription = "شعار محلل الشطرنج الذكي",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.2.dp, BurnishedGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "محلل الشطرنج الذكي" else "Smart Chess Analyzer",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Row 2: Stockfish UCI Engine Specs Pill (Always LTR monospace)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassPillDark)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onEngineBadgeClick)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .testTag("engine_spec_pill"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Stockfish UCI  •  Depth $engineDepth  •  Elo $engineElo",
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CyanTextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(color = GlassBorderSubtle, thickness = 1.dp)

        // Row 3: AI_CHESS Lock Pill + Language Selector Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // AI_CHESS lock pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassPillDark)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onEngineBadgeClick)
                    .padding(horizontal = 12.dp)
                    .testTag("ai_chess_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "AI_CHESS",
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = IvoryText
                )
            }

            // Language selector pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyanGlassBg)
                    .border(1.dp, CyanBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLanguage)
                    .padding(horizontal = 12.dp)
                    .testTag("language_selector_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "العربية" else "English",
                    style = MaterialTheme.typography.titleSmall,
                    color = IvoryText
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = CyanTextBright,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Row 4: Clear Cache (Gold) + Sign In / Account (Navy-Cyan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clear Cache Button (Warm Amber-Gold)
            Row(
                modifier = Modifier
                    .weight(1.15f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldGlassBg)
                    .border(1.dp, GoldBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onClearCache)
                    .padding(horizontal = 10.dp)
                    .testTag("clear_cache_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "مسح الذاكرة المؤقتة" else "Clear Cache",
                    style = MaterialTheme.typography.labelLarge,
                    color = BurnishedGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Sign In / Account Management Button
            Row(
                modifier = Modifier
                    .weight(0.95f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassPillDark)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isSigningIn, onClick = onAuthActionClick)
                    .padding(horizontal = 10.dp)
                    .testTag("header_auth_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ElectricCyan
                    )
                } else {
                    Icon(
                        imageVector = if (isSignedIn) Icons.AutoMirrored.Filled.Logout else Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isSignedIn && !userDisplayName.isNullOrBlank() -> userDisplayName.split(" ").first()
                            isSignedIn -> if (isArabic) "حسابي" else "Account"
                            else -> if (isArabic) "تسجيل الدخول" else "Sign In"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = GlassBorderSubtle, thickness = 1.dp)

        // Row 5 & 6: 6-Section Interactive Navigation Grid (2 rows x 3 columns)
        val topRow = listOf(HubSection.BOARD_ANALYSIS, HubSection.COACH, HubSection.PUZZLES)
        val bottomRow = listOf(HubSection.TRAPS, HubSection.TACTICS, HubSection.BEST_MOVE)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topRow.forEach { section ->
                    SectionNavPill(
                        section = section,
                        selected = activeSection == section,
                        isArabic = isArabic,
                        onClick = { onSelectSection(section) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bottomRow.forEach { section ->
                    SectionNavPill(
                        section = section,
                        selected = activeSection == section,
                        isArabic = isArabic,
                        onClick = { onSelectSection(section) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionNavPill(
    section: HubSection,
    selected: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) ElectricCyan else Color.Transparent
    val contentColor = if (selected) OnElectricCyan else IvoryText

    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(section.tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = section.icon,
            contentDescription = section.titleAr,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (isArabic) section.titleAr else section.titleEn,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Card 2: Cloud Status & Smart Refresh Glass Bar
 */
@Composable
fun CloudSyncStatusBar(
    isSignedIn: Boolean,
    isRefreshing: Boolean,
    isArabic: Boolean,
    savedGamesCount: Int,
    onOpenCloudArchive: () -> Unit,
    onSmartRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "smart_refresh_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GlassCardBg)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Right side (in RTL): Cloud Connected indicator (clickable to open Cloud Archive)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenCloudArchive)
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("cloud_status_indicator"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSignedIn) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                contentDescription = null,
                tint = if (isSignedIn) CloudMint else BurnishedGold,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = when {
                        isSignedIn && isArabic -> "السحابة متصلة"
                        isSignedIn -> "Cloud Connected"
                        isArabic -> "السحابة غير متصلة"
                        else -> "Cloud Offline"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSignedIn) CloudMint else BurnishedGold
                )
                if (isSignedIn && savedGamesCount > 0) {
                    Text(
                        text = if (isArabic) "$savedGamesCount مباريات محفوظة • اضغط للعرض" else "$savedGamesCount saved games",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Left side (in RTL): Smart Refresh Button
        Row(
            modifier = Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CyanGlassBg)
                .border(1.dp, CyanBorder, RoundedCornerShape(12.dp))
                .clickable(onClick = onSmartRefresh)
                .padding(horizontal = 14.dp)
                .testTag("smart_refresh_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "تحديث ذكي",
                tint = ElectricCyan,
                modifier = Modifier
                    .size(19.dp)
                    .rotate(if (isRefreshing) spinAngle else 0f)
            )
            Text(
                text = if (isArabic) "تحديث ذكي" else "Smart Refresh",
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText
            )
        }
    }
}

/**
 * Card 3: Prominent Grandmaster Legends Hall Banner with "العب مباشرة" CTA button
 */
@Composable
fun LegendsPlayBannerCard(
    isArabic: Boolean,
    onPlayDirectly: () -> Unit,
    onToggleFocusMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1376f / 768f)
            .clip(RoundedCornerShape(20.dp))
            .border(1.2.dp, GoldBorder.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            .testTag("legends_banner_card")
    ) {
        // User's official Grandmaster Legends Hall artwork (includes ornate Arabic calligraphy plaque)
        Image(
            painter = painterResource(id = R.drawable.img_legends_hall_official),
            contentDescription = "أساطير الشطرنج الخالدة",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle bottom-edge vignette so the bottom CTA button and corner focus button integrate cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color(0x8A060A0F)
                        )
                    )
                )
        )

        // Bottom Center Prominent CTA Button: "العب مباشرة" with high-res waving Algerian flag
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .widthIn(min = 228.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, BurnishedGold, RoundedCornerShape(14.dp))
                .clickable(onClick = onPlayDirectly)
                .testTag("play_directly_button"),
            contentAlignment = Alignment.Center
        ) {
            WavingAlgeriaFlagBackground(
                modifier = Modifier.matchParentSize()
            )

            // Soft translucent center scrim so the golden label stays razor-sharp over both green & white silk
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x45030B06),
                                Color(0x66040A0D),
                                Color(0x45030B06)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier.padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = Color(0xFFFFD875),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isArabic) "العب مباشرة" else "Play Now",
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(
                            color = Color(0xEB000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFE082)
                )
            }
        }

        // Bottom-end corner focus/fullscreen board button
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xAA0C131C))
                .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleFocusMode)
                .testTag("toggle_focus_mode_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CenterFocusWeak,
                contentDescription = "وضع التركيز على الرقعة",
                tint = IvoryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Large rectangular waving-flag banner placed directly below the Legends image:
 * "العب مع صديق" with Share icon & real-time Firebase room status.
 */
@Composable
fun PlayWithFriendBannerCard(
    isArabic: Boolean,
    activeRoomCode: String?,
    onOpenFriendMatch: () -> Unit,
    onQuickShareRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.6.dp, BurnishedGold, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenFriendMatch)
            .testTag("play_with_friend_banner"),
        contentAlignment = Alignment.Center
    ) {
        // Same crisp 4K-grade waving Algerian flag cloth simulation
        WavingAlgeriaFlagBackground(
            modifier = Modifier.matchParentSize()
        )

        // Balanced translucent overlay so golden Arabic typography & share icon read razor-sharp
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0x73040A0D),
                            Color(0x88040B0E),
                            Color(0x73040A0D)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isArabic) "العب مع صديق" else "Play with a Friend",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        shadow = Shadow(
                            color = Color(0xF2000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFE082),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        activeRoomCode != null && isArabic -> "غرفة نشطة الآن • الكود: $activeRoomCode"
                        activeRoomCode != null -> "Active Room • Code: $activeRoomCode"
                        isArabic -> "إنشاء كود غرفة فريد ومزامنة لحظية عبر Firebase"
                        else -> "Create unique room code & sync live via Firebase"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        shadow = Shadow(
                            color = Color(0xE6000000),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(12.dp))

            // Prominent Share Icon Button (48dp+ touch target)
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xB808121B))
                    .border(1.4.dp, Color(0xFFFFD875), RoundedCornerShape(14.dp))
                    .clickable(onClick = onQuickShareRoom)
                    .testTag("play_with_friend_share_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = if (isArabic) "مشاركة كود الغرفة" else "Share room code",
                    tint = Color(0xFFFFE082),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * High-definition 60fps cloth-wave renderer for the Algerian flag inside the "العب مباشرة" CTA.
 * Uses the native nodpi flag texture with 56 vertical fabric strips, dual-harmonic wind displacement,
 * FilterQuality.High sampling, and real-time specular silk highlights + fold shadows.
 */
@Composable
private fun WavingAlgeriaFlagBackground(
    modifier: Modifier = Modifier
) {
    val flagBitmap = ImageBitmap.imageResource(id = R.drawable.img_algeria_flag_waving)
    val infiniteTransition = rememberInfiniteTransition(label = "algeria_flag_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flag_wave_phase"
    )

    Canvas(modifier = modifier) {
        val dstW = size.width
        val dstH = size.height
        if (dstW <= 0f || dstH <= 0f) return@Canvas

        // Crop inside the full-resolution texture so vibrant cloth, crescent & star fill 100% of the button
        val srcLeft = (flagBitmap.width * 0.05f).roundToInt()
        val srcRight = (flagBitmap.width * 0.90f).roundToInt()
        val srcTop = (flagBitmap.height * 0.14f).roundToInt()
        val srcBottom = (flagBitmap.height * 0.86f).roundToInt()
        val srcSpanW = (srcRight - srcLeft).coerceAtLeast(1)
        val srcSpanH = (srcBottom - srcTop).coerceAtLeast(1)

        val strips = 56
        val bleedY = (dstH * 0.22f).roundToInt()
        val drawH = (dstH + bleedY * 2).roundToInt()
        val maxAmp = dstH * 0.09f

        for (i in 0 until strips) {
            val t0 = i / strips.toFloat()
            val t1 = (i + 1) / strips.toFloat()
            val tMid = (t0 + t1) * 0.5f

            val sx0 = srcLeft + (srcSpanW * t0).roundToInt()
            val sx1 = srcLeft + (srcSpanW * t1).roundToInt()
            val sw = (sx1 - sx0).coerceAtLeast(1)

            val dx0 = (dstW * t0).roundToInt()
            val dx1 = (dstW * t1).roundToInt()
            // +1px overlap eliminates sub-pixel seams between adjacent cloth slices
            val dw = (dx1 - dx0 + 1).coerceAtLeast(1)

            val wave = sin(tMid * 7.2f - phase) * 0.72f + sin(tMid * 13.5f - phase * 1.45f) * 0.28f
            val envelope = 0.35f + 0.65f * tMid
            val dy = (wave * maxAmp * envelope).roundToInt()

            drawImage(
                image = flagBitmap,
                srcOffset = IntOffset(sx0, srcTop),
                srcSize = IntSize(sw, srcSpanH),
                dstOffset = IntOffset(dx0, -bleedY + dy),
                dstSize = IntSize(dw, drawH),
                filterQuality = FilterQuality.High
            )

            // Dynamic silk fold shading & specular crest sheen synced to the exact wave slope
            val slope = cos(tMid * 7.2f - phase) * envelope
            if (slope > 0f) {
                drawRect(
                    color = Color.White.copy(alpha = (slope * 0.19f).coerceIn(0f, 0.20f)),
                    topLeft = Offset(dx0.toFloat(), 0f),
                    size = Size(dw.toFloat(), dstH)
                )
            } else {
                drawRect(
                    color = Color.Black.copy(alpha = (-slope * 0.24f).coerceIn(0f, 0.26f)),
                    topLeft = Offset(dx0.toFloat(), 0f),
                    size = Size(dw.toFloat(), dstH)
                )
            }
        }
    }
}
